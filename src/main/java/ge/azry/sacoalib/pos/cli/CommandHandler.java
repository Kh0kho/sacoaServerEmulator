package ge.azry.sacoalib.pos.cli;

import ge.azry.sacoalib.pos.PosEmulator;
import java.io.IOException;

public interface CommandHandler {
  String getCommandName();

  void handleCommand(PosEmulator posEmulator, String[] args) throws IOException;
}
