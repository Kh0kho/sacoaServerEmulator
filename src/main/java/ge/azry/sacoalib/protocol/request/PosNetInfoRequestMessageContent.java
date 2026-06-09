package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.IOException;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NonNull;

@Data
@AllArgsConstructor
public class PosNetInfoRequestMessageContent implements BinarySerializable {
  private static final int MAC_ADDRESS_BYTES_LENGTH = 6;
  private static final int IP_ADDRESS_BYTES_LENGTH = 4;

  private @NonNull String macAddress;
  private @NonNull String ip;

  public PosNetInfoRequestMessageContent(byte @NonNull [] data) {
    if (data.length < MAC_ADDRESS_BYTES_LENGTH + IP_ADDRESS_BYTES_LENGTH) {
      throw new IllegalArgumentException("Invalid data length for network data");
    }

    byte[] macBytes = Arrays.copyOf(data, MAC_ADDRESS_BYTES_LENGTH);
    byte[] ipBytes =
        Arrays.copyOfRange(
            data, MAC_ADDRESS_BYTES_LENGTH, MAC_ADDRESS_BYTES_LENGTH + IP_ADDRESS_BYTES_LENGTH);
    this.macAddress = BinUtils.deserializeMac(macBytes);
    this.ip = BinUtils.deserializeIp(ipBytes);
  }

  @Override
  public byte[] serialize() throws IOException {
    byte[] serializedMac = BinUtils.serializeMac(macAddress);
    byte[] serializedIp = BinUtils.serializeIp(ip);
    byte[] result = new byte[serializedMac.length + serializedIp.length];
    System.arraycopy(serializedMac, 0, result, 0, serializedMac.length);
    System.arraycopy(serializedIp, 0, result, serializedMac.length, serializedIp.length);
    return result;
  }
}
