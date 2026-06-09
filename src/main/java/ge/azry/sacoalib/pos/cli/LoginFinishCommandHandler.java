package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import java.io.IOException;

public class LoginFinishCommandHandler implements CommandHandler {
  private static final String COMMAND_NAME = "login_finish";

  @Override
  public String getCommandName() {
    return COMMAND_NAME;
  }

  @Override
  public void handleCommand(PosEmulator posEmulator, String[] args) throws IOException {
    posEmulator.sendLoginFinish();
  }
}
