package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import java.io.IOException;

public class UpdateFilesCommandHandler implements CommandHandler {
  public static final String COMMAND_NAME = "update";

  public String getCommandName() {
    return COMMAND_NAME;
  }

  public void handleCommand(PosEmulator posEmulator, String[] args) throws IOException {
    posEmulator.sendUpdateFiles();
  }
}
