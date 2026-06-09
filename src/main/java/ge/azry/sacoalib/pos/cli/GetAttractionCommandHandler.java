package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import ge.azry.sacoalib.protocol.response.GetAttractionResult;
import java.io.IOException;

public class GetAttractionCommandHandler implements CommandHandler {
  private static final String COMMAND_NAME = "get_attraction";

  @Override
  public String getCommandName() {
    return COMMAND_NAME;
  }

  @Override
  public void handleCommand(PosEmulator posEmulator, String[] args) throws IOException {
    GetAttractionResult result = posEmulator.sendGetAttraction();
    System.out.println(result);
  }
}
