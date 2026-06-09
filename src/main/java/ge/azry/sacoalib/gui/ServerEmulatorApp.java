package ge.azry.sacoalib.gui;

import ge.azry.sacoalib.server.PosServerEmulator;
import ge.azry.sacoalib.server.PosServerEmulator.PlayResponseConfig;
import ge.azry.sacoalib.server.ServerEventListener;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ServerEmulatorApp extends Application {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Server state
    private PosServerEmulator server;
    private Thread serverThread;
    private volatile boolean running = false;

    // Config panel controls
    private TextField hostField;
    private TextField portField;
    private TextField priceField;
    private ToggleGroup playGroup;
    private RadioButton allowedRadio;
    private RadioButton addBalanceRadio;
    private RadioButton declinedRadio;
    private TextField amountField;

    // Action controls
    private Button startStopButton;
    private Button applyButton;

    // Log area
    private TextArea logArea;

    // Status bar
    private Label statusLabel;
    private Label statusDot;

    @Override
    public void start(Stage stage) {
        stage.setTitle("Sacoa POS Server Emulator");
        stage.setMinWidth(820);
        stage.setMinHeight(560);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #1e1e2e;");

        root.setLeft(buildControlPanel());
        root.setCenter(buildLogPanel());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 900, 620);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> {
            stopServer();
            Platform.exit();
        });
        stage.show();

        log("Ready. Configure host/port and press Start.");
    }

    // ─── Left control panel ───────────────────────────────────────────────────

    private VBox buildControlPanel() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.setPrefWidth(270);
        panel.setStyle("-fx-background-color: #181825;");

        Label title = new Label("POS Server Emulator");
        title.setFont(Font.font("System", FontWeight.BOLD, 14));
        title.setTextFill(Color.web("#cdd6f4"));

        panel.getChildren().addAll(
                title,
                separator(),
                buildServerSection(),
                separator(),
                buildAttractionSection(),
                separator(),
                buildPlayResponseSection()
        );
        return panel;
    }

    private VBox buildServerSection() {
        VBox box = new VBox(8);

        Label header = sectionLabel("Server");

        hostField = styledTextField("0.0.0.0");
        portField = styledTextField("3050");

        startStopButton = new Button("Start Server");
        startStopButton.setMaxWidth(Double.MAX_VALUE);
        startStopButton.setStyle(buttonStyle("#a6e3a1", "#1e1e2e"));
        startStopButton.setOnAction(e -> toggleServer());

        box.getChildren().addAll(
                header,
                fieldRow("Host", hostField),
                fieldRow("Port", portField),
                startStopButton
        );
        return box;
    }

    private VBox buildAttractionSection() {
        VBox box = new VBox(8);
        Label header = sectionLabel("Attraction Price");

        priceField = styledTextField("2.00");

        box.getChildren().addAll(header, fieldRow("Price", priceField));
        return box;
    }

    private VBox buildPlayResponseSection() {
        VBox box = new VBox(8);
        Label header = sectionLabel("Play Response");

        playGroup = new ToggleGroup();
        allowedRadio   = styledRadio("Allowed",     playGroup);
        addBalanceRadio = styledRadio("Add Balance", playGroup);
        declinedRadio  = styledRadio("Declined",    playGroup);
        allowedRadio.setSelected(true);

        amountField = styledTextField("15.00");

        // Enable/disable amount field based on selection
        playGroup.selectedToggleProperty().addListener((obs, o, n) -> {
            boolean needsAmount = n == allowedRadio || n == addBalanceRadio;
            amountField.setDisable(!needsAmount);
        });

        applyButton = new Button("Apply Config");
        applyButton.setMaxWidth(Double.MAX_VALUE);
        applyButton.setStyle(buttonStyle("#89b4fa", "#1e1e2e"));
        applyButton.setOnAction(e -> applyConfig());

        box.getChildren().addAll(
                header,
                allowedRadio,
                addBalanceRadio,
                declinedRadio,
                fieldRow("Amount", amountField),
                applyButton
        );
        return box;
    }

    // ─── Right log panel ──────────────────────────────────────────────────────

    private VBox buildLogPanel() {
        VBox panel = new VBox(8);
        panel.setPadding(new Insets(20, 20, 8, 8));

        Label header = new Label("Event Log");
        header.setFont(Font.font("System", FontWeight.BOLD, 13));
        header.setTextFill(Color.web("#cdd6f4"));

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(false);
        logArea.setStyle(
                "-fx-control-inner-background: #11111b;" +
                "-fx-text-fill: #cdd6f4;" +
                "-fx-font-family: 'Monospaced';" +
                "-fx-font-size: 12;"
        );
        VBox.setVgrow(logArea, Priority.ALWAYS);

        Button clearBtn = new Button("Clear Log");
        clearBtn.setStyle(buttonStyle("#6c7086", "#1e1e2e"));
        clearBtn.setOnAction(e -> logArea.clear());

        HBox topRow = new HBox(header);
        topRow.setAlignment(Pos.CENTER_LEFT);

        HBox bottomRow = new HBox(clearBtn);
        bottomRow.setAlignment(Pos.CENTER_RIGHT);

        panel.getChildren().addAll(topRow, logArea, bottomRow);
        return panel;
    }

    // ─── Status bar ───────────────────────────────────────────────────────────

    private HBox buildStatusBar() {
        HBox bar = new HBox(8);
        bar.setPadding(new Insets(6, 16, 6, 16));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #11111b;");

        statusDot = new Label("●");
        statusDot.setTextFill(Color.web("#6c7086"));
        statusDot.setFont(Font.font(14));

        statusLabel = new Label("Stopped");
        statusLabel.setTextFill(Color.web("#6c7086"));
        statusLabel.setFont(Font.font("System", 12));

        bar.getChildren().addAll(statusDot, statusLabel);
        return bar;
    }

    // ─── Server control ───────────────────────────────────────────────────────

    private void toggleServer() {
        if (running) {
            stopServer();
        } else {
            startServer();
        }
    }

    private void startServer() {
        String host = hostField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            log("ERROR: Invalid port number.");
            return;
        }

        ServerEventListener listener = new ServerEventListener() {
            @Override public void onStart(String h, int p) {
                Platform.runLater(() -> {
                    running = true;
                    setRunningState(true, h, p);
                    log("Server started on " + h + ":" + p);
                });
            }
            @Override public void onConnected(String addr, int p) {
                Platform.runLater(() -> log("Client connected: " + addr + ":" + p));
            }
            @Override public void onConnectionClosed(String addr, int p) {
                Platform.runLater(() -> log("Client disconnected: " + addr + ":" + p));
            }
            @Override public void onPacketReceived(byte[] data) {
                Platform.runLater(() -> log(">> " + PacketFormatter.formatReceived(data)));
            }
            @Override public void onPacketSent(byte[] data) {
                Platform.runLater(() -> log("<< " + PacketFormatter.formatSent(data)));
            }
            @Override public void onException(Exception e) {
                Platform.runLater(() -> {
                    log("ERROR: " + e.getMessage());
                    running = false;
                    setRunningState(false, null, 0);
                });
            }
        };

        server = new PosServerEmulator(host, port, listener);
        applyConfigToServer(server);

        serverThread = new Thread(server::start, "pos-server");
        serverThread.setDaemon(true);
        serverThread.start();

        startStopButton.setDisable(true);
        hostField.setDisable(true);
        portField.setDisable(true);
    }

    private void stopServer() {
        if (server != null) server.stop();
        running = false;
        setRunningState(false, null, 0);
        log("Server stopped.");
    }

    private void setRunningState(boolean on, String host, int port) {
        startStopButton.setDisable(false);
        hostField.setDisable(on);
        portField.setDisable(on);

        if (on) {
            startStopButton.setText("Stop Server");
            startStopButton.setStyle(buttonStyle("#f38ba8", "#1e1e2e"));
            statusDot.setTextFill(Color.web("#a6e3a1"));
            statusLabel.setTextFill(Color.web("#a6e3a1"));
            statusLabel.setText("Running on " + host + ":" + port);
        } else {
            startStopButton.setText("Start Server");
            startStopButton.setStyle(buttonStyle("#a6e3a1", "#1e1e2e"));
            statusDot.setTextFill(Color.web("#6c7086"));
            statusLabel.setTextFill(Color.web("#6c7086"));
            statusLabel.setText("Stopped");
        }
    }

    // ─── Config ───────────────────────────────────────────────────────────────

    private void applyConfig() {
        if (server == null) {
            log("INFO: Config will be applied when the server starts.");
            return;
        }
        applyConfigToServer(server);
        log("Config applied.");
    }

    private void applyConfigToServer(PosServerEmulator s) {
        try {
            long[] price = parseDecimal(priceField.getText().trim());
            s.attractionPrice(price[0], (int) price[1]);
        } catch (NumberFormatException e) {
            log("ERROR: Invalid price value.");
            return;
        }

        Toggle selected = playGroup.getSelectedToggle();
        if (selected == allowedRadio) {
            try {
                long[] amt = parseDecimal(amountField.getText().trim());
                s.playResponse(PlayResponseConfig.allowed(amt[0], (int) amt[1]));
            } catch (NumberFormatException e) {
                log("ERROR: Invalid amount value.");
            }
        } else if (selected == addBalanceRadio) {
            try {
                long[] amt = parseDecimal(amountField.getText().trim());
                s.playResponse(PlayResponseConfig.addBalance(amt[0], (int) amt[1]));
            } catch (NumberFormatException e) {
                log("ERROR: Invalid amount value.");
            }
        } else {
            s.playResponse(PlayResponseConfig.declined());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void log(String msg) {
        String line = "[" + LocalTime.now().format(TIME_FMT) + "] " + msg + "\n";
        logArea.appendText(line);
    }

    private static long[] parseDecimal(String s) {
        int dot = s.indexOf('.');
        if (dot == -1) return new long[]{Long.parseLong(s), 0};
        String intPart = s.substring(0, dot);
        String fracPart = s.substring(dot + 1);
        if (fracPart.isEmpty()) return new long[]{Long.parseLong(intPart), 0};
        long amount = Long.parseLong(intPart) * pow10(fracPart.length()) + Long.parseLong(fracPart);
        return new long[]{amount, fracPart.length()};
    }

    private static long pow10(int n) {
        long r = 1;
        for (int i = 0; i < n; i++) r *= 10;
        return r;
    }

    // ─── Style helpers ────────────────────────────────────────────────────────

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("System", FontWeight.BOLD, 12));
        l.setTextFill(Color.web("#89b4fa"));
        return l;
    }

    private Separator separator() {
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #313244;");
        return sep;
    }

    private HBox fieldRow(String labelText, TextField field) {
        Label lbl = new Label(labelText);
        lbl.setTextFill(Color.web("#a6adc8"));
        lbl.setMinWidth(50);
        HBox row = new HBox(8, lbl, field);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(field, Priority.ALWAYS);
        return row;
    }

    private TextField styledTextField(String prompt) {
        TextField tf = new TextField(prompt);
        tf.setStyle(
                "-fx-background-color: #313244;" +
                "-fx-text-fill: #cdd6f4;" +
                "-fx-prompt-text-fill: #6c7086;" +
                "-fx-border-color: #45475a;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;"
        );
        return tf;
    }

    private RadioButton styledRadio(String text, ToggleGroup group) {
        RadioButton rb = new RadioButton(text);
        rb.setToggleGroup(group);
        rb.setTextFill(Color.web("#cdd6f4"));
        rb.setStyle("-fx-font-size: 12;");
        return rb;
    }

    private String buttonStyle(String fg, String bg) {
        return "-fx-background-color: transparent;" +
               "-fx-text-fill: " + fg + ";" +
               "-fx-border-color: " + fg + ";" +
               "-fx-border-radius: 4;" +
               "-fx-background-radius: 4;" +
               "-fx-padding: 6 12;" +
               "-fx-cursor: hand;";
    }

    public static void main(String[] args) {
        launch(args);
    }
}
