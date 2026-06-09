package ge.azry.sacoalib.protocol.request;

import lombok.NonNull;

public class LoginFinishRequestMessageContent extends PosNetInfoRequestMessageContent {

  public LoginFinishRequestMessageContent(byte @NonNull [] data) {
    super(data);
  }

  public LoginFinishRequestMessageContent(@NonNull String macAddress, @NonNull String ip) {
    super(macAddress, ip);
  }
}
