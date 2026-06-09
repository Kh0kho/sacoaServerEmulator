package ge.azry.sacoalib.protocol.packet;

import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import lombok.Data;

@Data
public class PacketEntry implements BinarySerializable {
  private final byte tag;
  private final byte length;
  private final byte[] value;

  public PacketEntry(byte tag, byte[] value) {
    if (value.length > 255) {
      throw new IllegalArgumentException("Value length must be between 0 and 255");
    }
    this.tag = tag;
    this.length = (byte) value.length;
    this.value = value;
  }

  public PacketEntry(byte[] data) {
    if (data.length < 3) {
      throw new IllegalArgumentException("Data too short to contain tag and length");
    }
    this.tag = (byte) Byte.toUnsignedInt(data[0]);
    this.length = (byte) Byte.toUnsignedInt(data[1]);
    if (data.length != 2 + length) {
      throw new IllegalArgumentException("Data too short to contain value");
    }
    this.value = Arrays.copyOfRange(data, 2, 2 + length);
  }

  public byte[] serialize() throws IOException {
    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    outputStream.write(tag);
    outputStream.write(length);
    outputStream.write(value);
    return outputStream.toByteArray();
  }
}
