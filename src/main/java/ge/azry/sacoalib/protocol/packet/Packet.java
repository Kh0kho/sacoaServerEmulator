package ge.azry.sacoalib.protocol.packet;

import ge.azry.sacoalib.TwosComplementChecksum;
import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Packet implements BinarySerializable {
  private static final byte[] PACKET_PREFIX = {(byte) 0x8e, 0x02};
  private static final byte PACKET_SUFFIX = (byte) 0xff;
  private static final List<Integer> PREFERRED_TAG_ORDER =
      Arrays.asList(0x94, 0x81, 0x82, 0x8b, 0x8c, 0x80, 0x8a);

  private final Map<Byte, PacketEntry> entries = new HashMap<>();

  public Packet(byte[] data) {
    validatePacket(data);

    int i = PACKET_PREFIX.length + 2;
    while (i < data.length - 1) {
      if (i + 2 > data.length) {
        throw new IllegalArgumentException("Data too short to contain tag and length");
      }
      int entryLength = Byte.toUnsignedInt(data[i + 1]);
      int totalLen = 2 + entryLength;
      if (i + totalLen > data.length) {
        throw new IllegalArgumentException("Not enough data to read entry");
      }

      byte[] entryData = Arrays.copyOfRange(data, i, i + totalLen);
      PacketEntry entry = new PacketEntry(entryData);
      if (this.getEntries().containsKey(entry.getTag())) {
        throw new IllegalArgumentException("Duplicate entry tag found: " + entry.getTag());
      }
      this.addEntry(entry);
      i += totalLen;
    }
  }

  public Packet addEntry(PacketEntry entry) {
    this.entries.put(entry.getTag(), entry);
    return this;
  }

  public byte[] serialize() throws IOException {
    byte[] serializedEntries = serializeEntries();
    byte checksum = TwosComplementChecksum.calculateChecksum(serializedEntries);

    ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    outputStream.write(PACKET_PREFIX);
    outputStream.write(checksum);
    outputStream.write((byte) serializedEntries.length + 1);
    outputStream.write(serializedEntries);
    outputStream.write(PACKET_SUFFIX);

    return outputStream.toByteArray();
  }

  private byte[] serializeEntries() throws IOException {
    Set<Byte> seen = new HashSet<>();
    List<byte[]> serializedEntries = new ArrayList<>();

    for (int tag : PREFERRED_TAG_ORDER) {
      if (!entries.containsKey((byte) tag)) continue;
      PacketEntry entry = entries.get((byte) tag);
      serializedEntries.add(entry.serialize());
      seen.add(entry.getTag());
    }

    for (Map.Entry<Byte, PacketEntry> entry : entries.entrySet()) {
      if (seen.contains(entry.getKey())) {
        continue;
      }
      serializedEntries.add(entry.getValue().serialize());
      seen.add(entry.getKey());
    }

    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    for (byte[] f : serializedEntries) {
      baos.write(f);
    }
    byte[] result = baos.toByteArray();

    if (result.length + 1 > 255) {
      throw new IllegalArgumentException(
          "Serialized entries length exceeds 255 bytes: " + result.length);
    }

    return result;
  }

  private static void validatePacket(byte[] data) {
    if (data.length < PACKET_PREFIX.length + 2) {
      throw new IllegalArgumentException("Data too short to contain header");
    }
    for (int i = 0; i < PACKET_PREFIX.length; i++) {
      if (data[i] != PACKET_PREFIX[i]) {
        throw new IllegalArgumentException("Prefix does not match expected value");
      }
    }
    if (data[data.length - 1] != PACKET_SUFFIX) {
      throw new IllegalArgumentException("Suffix does not match expected value");
    }

    int length = Byte.toUnsignedInt(data[3]);
    if (data.length != length + PACKET_PREFIX.length + 2) {
      throw new IllegalArgumentException("Data too short to contain all entries");
    }
  }
}
