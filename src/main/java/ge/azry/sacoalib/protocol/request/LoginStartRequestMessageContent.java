package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import java.io.IOException;
import lombok.NonNull;

public class LoginStartRequestMessageContent extends PosNetInfoRequestMessageContent {
  private static final byte[] LOGIN_START_PAYLOAD_SUFFIX =
      BinUtils.hexStringToByteArray("ff007c0000df00");

  public LoginStartRequestMessageContent(byte @NonNull [] data) {
    super(data);
  }

  public LoginStartRequestMessageContent(@NonNull String macAddress, @NonNull String ip) {
    super(macAddress, ip);
  }

  @Override
  public byte[] serialize() throws IOException {
    byte[] serializedNetInfo = super.serialize();
    byte[] result = new byte[serializedNetInfo.length + LOGIN_START_PAYLOAD_SUFFIX.length];
    System.arraycopy(serializedNetInfo, 0, result, 0, serializedNetInfo.length);
    System.arraycopy(
        LOGIN_START_PAYLOAD_SUFFIX,
        0,
        result,
        serializedNetInfo.length,
        LOGIN_START_PAYLOAD_SUFFIX.length);
    return result;
  }
}
