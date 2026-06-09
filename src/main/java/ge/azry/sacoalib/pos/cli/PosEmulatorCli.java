package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.net.SocketFactory;

public class PosEmulatorCli {
  private static final short posId = 1010;
  private static final String serverHost = "127.0.0.1";
  private static final short serverPort = 3050;

  private static final Map<String, CommandHandler> commandHandlers =
      Stream.of(
              new HeartbeatCommandHandler(),
              new LoginStartCommandHandler(),
              new LoginFinishCommandHandler(),
              new GetAttractionCommandHandler(),
              new PlayRequestCommandHandler(),
              new UpdateFilesCommandHandler())
          .collect(Collectors.toMap(CommandHandler::getCommandName, handler -> handler));

  public static void main(String[] args) {
    System.out.println("*** Sacoa POS Emulator ***");

    Scanner scanner = new Scanner(System.in);
    PosEmulator posEmulator =
        new PosEmulator(posId, serverHost, serverPort, SocketFactory.getDefault(), 0);
    printAvailableCommands();

    while (true) {
      System.out.print("pos> ");
      String input = scanner.nextLine().trim();

      if (input.isEmpty()) {
        continue;
      }

      if (input.equalsIgnoreCase("exit")) {
        System.out.println("Exiting POS Emulator. Goodbye!");
        break;
      }

      String[] tokens = input.split("\\s+");
      if (tokens.length == 0) continue;

      String command = tokens[0];

      CommandHandler handler = commandHandlers.get(command.toLowerCase());

      if (handler == null) {
        System.out.println("Unknown command: " + command);
        printAvailableCommands();
        continue;
      }

      try {
        handler.handleCommand(posEmulator, tokens);
      } catch (IOException e) {
        System.err.println("Error executing command '" + command + "': " + e.getMessage());
      } catch (Exception e) {
        System.err.println("Unexpected error: " + e.getMessage());
      }
      System.err.flush();
    }

    scanner.close();
  }

  private static void printAvailableCommands() {
    List<String> availableCommands = new LinkedList<>(commandHandlers.keySet());
    availableCommands.add("exit");
    String availableCommandsList = String.join(", ", availableCommands);
    System.out.println("Available commands: " + String.join(", ", availableCommandsList));
  }
}
