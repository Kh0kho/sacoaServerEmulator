package ge.azry.sacoalib.server;

import ge.azry.sacoalib.SequenceIdGenerator;
import ge.azry.sacoalib.protocol.MessageOp;
import ge.azry.sacoalib.protocol.packet.Packet;
import ge.azry.sacoalib.protocol.request.Request;
import ge.azry.sacoalib.protocol.response.Response;
import ge.azry.sacoalib.protocol.response.ResponseMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.Scanner;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PosServerEmulator {
  private final SequenceIdGenerator sequenceIdGenerator = new SequenceIdGenerator();
  private final EmulatedResponseMessageGenerator defaultGenerator =
      new EmulatedResponseMessageGenerator();

  private static final int EXPECTED_PACKET_SIZE = 68;
  private static final int CONTENT_SIZE = 28;

  private final String hostname;
  private final int port;
  private final ServerEventListener eventListener;

  // --- Configurable state (volatile for thread-safe updates while running) ---

  private volatile long attractionPrice = 200;
  private volatile int attractionPriceDecimalPlaces = 2;
  private volatile PlayResponseConfig playResponseConfig = PlayResponseConfig.allowed(15, 0);

  private volatile ServerSocket activeServerSocket;
  private volatile Socket activeClientSocket;
  private volatile boolean stopped = false;

  // --- Configuration API ---

  public PosServerEmulator attractionPrice(long price, int decimalPlaces) {
    this.attractionPrice = price;
    this.attractionPriceDecimalPlaces = decimalPlaces;
    return this;
  }

  public PosServerEmulator playResponse(PlayResponseConfig config) {
    this.playResponseConfig = config;
    return this;
  }

  // --- Play response configuration ---

  public static final class PlayResponseConfig {
    public enum Type { ALLOWED, ADD_BALANCE, DECLINED }

    public final Type type;
    public final long amount;
    public final int decimalPlaces;

    private PlayResponseConfig(Type type, long amount, int decimalPlaces) {
      this.type = type;
      this.amount = amount;
      this.decimalPlaces = decimalPlaces;
    }

    /** Play allowed — balance displayed on screen. */
    public static PlayResponseConfig allowed(long balance, int decimalPlaces) {
      return new PlayResponseConfig(Type.ALLOWED, balance, decimalPlaces);
    }

    /** Play denied — show "please add X" message. */
    public static PlayResponseConfig addBalance(long amountToAdd, int decimalPlaces) {
      return new PlayResponseConfig(Type.ADD_BALANCE, amountToAdd, decimalPlaces);
    }

    /** Play denied — no balance info shown. */
    public static PlayResponseConfig declined() {
      return new PlayResponseConfig(Type.DECLINED, 0, 0);
    }
  }

  public void stop() {
    stopped = true;
    ServerSocket s = activeServerSocket;
    if (s != null && !s.isClosed()) {
      try { s.close(); } catch (IOException ignored) {}
    }
    Socket c = activeClientSocket;
    if (c != null && !c.isClosed()) {
      try { c.close(); } catch (IOException ignored) {}
    }
  }

  // --- Server loop ---

  public void start() {
    if (hostname == null || hostname.isEmpty()) {
      throw new IllegalArgumentException("Hostname cannot be null or empty");
    }
    stopped = false;

    try (ServerSocket serverSocket = new ServerSocket()) {
      this.activeServerSocket = serverSocket;
      serverSocket.bind(new InetSocketAddress(hostname, port));
      this.eventListener.onStart(hostname, port);

      while (!stopped) {
        Socket clientSocket = serverSocket.accept();
        this.eventListener.onConnected(
            clientSocket.getInetAddress().getHostAddress(), clientSocket.getPort());

        handleConnection(clientSocket);
        this.eventListener.onConnectionClosed(
            clientSocket.getInetAddress().getHostAddress(), clientSocket.getPort());
      }
    } catch (IOException e) {
      if (!stopped) eventListener.onException(e);
    } finally {
      this.activeServerSocket = null;
    }
  }

  private void handleConnection(Socket clientSocket) {
    this.activeClientSocket = clientSocket;
    try (InputStream in = clientSocket.getInputStream();
        OutputStream out = clientSocket.getOutputStream()) {
      byte[] buffer = new byte[69];
      int bytesRead;
      while ((bytesRead = in.read(buffer)) != -1) {
        if (bytesRead != EXPECTED_PACKET_SIZE) {
          throw new IOException("Received packet size is not as expected: " + bytesRead);
        }
        byte[] packetBytes = Arrays.copyOf(buffer, bytesRead);
        this.eventListener.onPacketReceived(packetBytes);

        Packet packet;
        try {
          packet = new Packet(packetBytes);
        } catch (IllegalArgumentException e) {
          eventListener.onException(new IOException("Malformed packet: " + e.getMessage(), e));
          continue;
        }
        Request request = new Request(packet);
        Response response = getResponse(request);
        byte[] payload = response.toPacket().serialize();
        out.write(payload);
        out.flush();

        this.eventListener.onPacketSent(payload);
      }
    } catch (IOException e) {
      if (!stopped) eventListener.onException(e);
    } finally {
      this.activeClientSocket = null;
    }
  }

  // --- Response generation ---

  public Response getResponse(Request request) {
    if (request == null) {
      throw new IllegalArgumentException("Request cannot be null");
    }

    short seq = (short) sequenceIdGenerator.generate();
    MessageOp op = request.getMsg().getOp();

    ResponseMessage message;
    if (op == MessageOp.GET_ATTRACTION) {
      message = buildAttractionResponse(request.getMsg());
    } else if (op == MessageOp.PLAY) {
      message = buildPlayResponse(request.getMsg());
    } else {
      message = defaultGenerator.generate(request.getMsg());
    }

    return Response.builder().seq(seq).posId(request.getPosId()).msg(message).build();
  }

  private ResponseMessage buildAttractionResponse(
      ge.azry.sacoalib.protocol.request.RequestMessage requestMessage) {
    long price = attractionPrice;
    int decimalPlaces = attractionPriceDecimalPlaces;

    int numBytes = bytesNeeded(price);
    byte[] content = filledContent();

    content[0] = 0x06;
    content[1] = (byte) 0x8f;
    content[2] = 0x4f; // screenNumber
    content[3] = 0x03; // screenState
    content[4] = 0x02;
    content[5] = (byte) ((numBytes << 6) | (decimalPlaces & 0x3));
    writeBigEndian(content, 6, price, numBytes);

    return ResponseMessage.builder()
        .op(requestMessage.getOp())
        .seq(requestMessage.getSeq())
        .content(content)
        .build();
  }

  private ResponseMessage buildPlayResponse(
      ge.azry.sacoalib.protocol.request.RequestMessage requestMessage) {
    PlayResponseConfig config = playResponseConfig;
    byte[] content = filledContent();

    content[0] = (byte) 0x8a;
    content[2] = 0x01; // screenTime
    content[3] = 0x03; // screenType

    switch (config.type) {
      case ALLOWED: {
        int numBytes = bytesNeeded(config.amount);
        content[1] = (byte) 0x83; // BALANCE_SCREEN_NUMBER
        content[4] = (byte) ((numBytes << 6) | (config.decimalPlaces & 0x3));
        writeBigEndian(content, 5, config.amount, numBytes);
        int cmdOffset = 5 + numBytes;
        writeSecondCommand(content, cmdOffset, true);
        break;
      }
      case ADD_BALANCE: {
        int numBytes = bytesNeeded(config.amount);
        content[1] = (byte) 0x8b; // ADD_BALANCE_SCREEN_NUMBER
        content[4] = (byte) ((numBytes << 6) | (config.decimalPlaces & 0x3));
        writeBigEndian(content, 5, config.amount, numBytes);
        int cmdOffset = 5 + numBytes;
        writeSecondCommand(content, cmdOffset, false);
        break;
      }
      case DECLINED: {
        content[1] = (byte) 0x8c; // no balance, no add-balance
        content[4] = 0x00;        // displayedNumberLength=0
        writeSecondCommand(content, 5, false);
        break;
      }
    }

    return ResponseMessage.builder()
        .op(requestMessage.getOp())
        .seq(requestMessage.getSeq())
        .content(content)
        .build();
  }

  // --- Byte helpers ---

  /** Returns a 28-byte array filled with 0xff. */
  private static byte[] filledContent() {
    byte[] content = new byte[CONTENT_SIZE];
    Arrays.fill(content, (byte) 0xff);
    return content;
  }

  /** Writes the 0x8e command block (8 bytes) starting at offset. */
  private static void writeSecondCommand(byte[] content, int offset, boolean playAllowed) {
    content[offset]     = (byte) 0x8e;
    content[offset + 1] = (byte) (playAllowed ? 0xc0 : 0x00); // flags
    content[offset + 2] = (byte) (playAllowed ? 0x01 : 0x00); // playAllowed bit
    content[offset + 3] = 0x01;  // ticketMultiplier
    content[offset + 4] = 0x01;  // ticketsLimit high
    content[offset + 5] = (byte) 0xf4; // ticketsLimit low (500)
    content[offset + 6] = 0x00;  // totalTickets high
    content[offset + 7] = 0x00;  // totalTickets low
  }

  private static int bytesNeeded(long value) {
    if (value == 0) return 1;
    int n = 0;
    long v = value;
    while (v > 0) { v >>>= 8; n++; }
    return n;
  }

  private static void writeBigEndian(byte[] buf, int offset, long value, int numBytes) {
    for (int i = 0; i < numBytes; i++) {
      buf[offset + i] = (byte) ((value >> ((numBytes - 1 - i) * 8)) & 0xFF);
    }
  }

  // --- Entry point ---

  public static void main(String[] args) {
    PosServerEmulator server =
        new PosServerEmulator("0.0.0.0", 3050, new StdoutLoggingServerEventListener());

    Thread serverThread = new Thread(server::start, "pos-server");
    serverThread.setDaemon(true);
    serverThread.start();

    runCli(server);
  }

  private static void runCli(PosServerEmulator server) {
    Scanner scanner = new Scanner(System.in);
    printHelp();
    printStatus(server);

    while (true) {
      System.out.print("server> ");
      String line = scanner.nextLine().trim();
      if (line.isEmpty()) continue;

      String[] tokens = line.split("\\s+");
      String cmd = tokens[0].toLowerCase();

      try {
        switch (cmd) {
          case "price": {
            long[] parsed = parseDecimal(tokens[1]);
            server.attractionPrice(parsed[0], (int) parsed[1]);
            System.out.println("Attraction price set to " + formatDecimal(parsed[0], (int) parsed[1]));
            break;
          }
          case "allowed": {
            long[] parsed = parseDecimal(tokens[1]);
            server.playResponse(PlayResponseConfig.allowed(parsed[0], (int) parsed[1]));
            System.out.println("Play response: ALLOWED, balance=" + formatDecimal(parsed[0], (int) parsed[1]));
            break;
          }
          case "add-balance": {
            long[] parsed = parseDecimal(tokens[1]);
            server.playResponse(PlayResponseConfig.addBalance(parsed[0], (int) parsed[1]));
            System.out.println("Play response: ADD_BALANCE, amount=" + formatDecimal(parsed[0], (int) parsed[1]));
            break;
          }

          case "declined":
            server.playResponse(PlayResponseConfig.declined());
            System.out.println("Play response: DECLINED");
            break;

          case "status":
            printStatus(server);
            break;

          case "help":
            printHelp();
            break;

          case "exit":
            System.out.println("Shutting down.");
            System.exit(0);
            break;

          default:
            System.out.println("Unknown command: " + cmd);
            printHelp();
        }
      } catch (ArrayIndexOutOfBoundsException | NumberFormatException e) {
        System.out.println("Invalid arguments. Type 'help' for usage.");
      }
    }
  }

  private static void printStatus(PosServerEmulator server) {
    System.out.println("Current config:");
    System.out.println("  price    : " + formatDecimal(server.attractionPrice, server.attractionPriceDecimalPlaces));
    PlayResponseConfig cfg = server.playResponseConfig;
    switch (cfg.type) {
      case ALLOWED:
        System.out.println("  play     : allowed, balance=" + formatDecimal(cfg.amount, cfg.decimalPlaces));
        break;
      case ADD_BALANCE:
        System.out.println("  play     : add-balance, amount=" + formatDecimal(cfg.amount, cfg.decimalPlaces));
        break;
      case DECLINED:
        System.out.println("  play     : declined");
        break;
    }
  }

  private static void printHelp() {
    System.out.println("Commands:");
    System.out.println("  price <x.xx>        Set attraction price       (e.g. price 1.50)");
    System.out.println("  allowed <x.xx>      Play approved, show balance (e.g. allowed 3.28)");
    System.out.println("  add-balance <x.xx>  Play denied, show add amount (e.g. add-balance 2.00)");
    System.out.println("  declined            Play denied, no info");
    System.out.println("  status              Show current config");
    System.out.println("  help                Show this message");
    System.out.println("  exit                Shut down");
  }

  private static long[] parseDecimal(String s) {
    int dot = s.indexOf('.');
    if (dot == -1) {
      return new long[]{Long.parseLong(s), 0};
    }
    String intPart = s.substring(0, dot);
    String fracPart = s.substring(dot + 1);
    if (fracPart.isEmpty()) {
      return new long[]{Long.parseLong(intPart), 0};
    }
    long amount = Long.parseLong(intPart) * pow10(fracPart.length()) + Long.parseLong(fracPart);
    return new long[]{amount, fracPart.length()};
  }

  private static String formatDecimal(long amount, int decimals) {
    if (decimals == 0) return Long.toString(amount);
    long factor = pow10(decimals);
    return (amount / factor) + "." + String.format("%0" + decimals + "d", amount % factor);
  }

  private static long pow10(int n) {
    long result = 1;
    for (int i = 0; i < n; i++) result *= 10;
    return result;
  }
}
