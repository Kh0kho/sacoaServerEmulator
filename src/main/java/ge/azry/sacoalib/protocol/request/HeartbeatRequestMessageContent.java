package ge.azry.sacoalib.protocol.request;

import lombok.NonNull;

public class HeartbeatRequestMessageContent extends PosNetInfoRequestMessageContent {

  public HeartbeatRequestMessageContent(byte @NonNull [] data) {
    super(data);
  }

  public HeartbeatRequestMessageContent(@NonNull String macAddress, @NonNull String ip) {
    super(macAddress, ip);
  }
}
