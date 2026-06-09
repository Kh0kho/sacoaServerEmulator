package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import ge.azry.sacoalib.protocol.response.PlayResult;
import java.io.IOException;

public class PlayRequestCommandHandler implements CommandHandler {
  private static final String COMMAND_NAME = "play";

  @Override
  public String getCommandName() {
    return COMMAND_NAME;
  }

  @Override
  public void handleCommand(PosEmulator posEmulator, String[] args) throws IOException {
    if (args.length < 2) {
      System.out.println("Usage: " + COMMAND_NAME + " <cardId>");
      return;
    }

    int cardId = Integer.parseInt(args[1]);
    PlayResult response = posEmulator.sendPlayRequest(cardId);
    System.out.println(response);
  }
}
