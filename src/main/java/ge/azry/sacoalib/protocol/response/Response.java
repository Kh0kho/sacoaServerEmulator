package ge.azry.sacoalib.protocol.response;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.packet.Packet;
import ge.azry.sacoalib.protocol.packet.PacketEntry;
import java.io.IOException;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Response {
  public static final byte SEQUENCE_TAG = (byte) 0x94;
  public static final byte POS_ID_TAG = (byte) 0x8c;
  public static final byte LEGACY_POS_ID_TAG = (byte) 0x8b;
  public static final byte UNKNOWN_TAG_80_TAG = (byte) 0x80;
  public static final byte MSG_TAG = (byte) 0x8a;

  private short seq;
  private int posId;
  private @NonNull ResponseMessage msg;
  private @Builder.Default byte unknownTag80 = (byte) 0x9f;

  public Response(Packet responsePacket) {
    Map<Byte, PacketEntry> entries = responsePacket.getEntries();
    this.seq = BinUtils.deserializeShort(requiredEntry(entries, SEQUENCE_TAG).getValue(), false);
    this.posId = BinUtils.deserializeInt(requiredPosIdEntry(entries).getValue(), true);
    this.msg = new ResponseMessage(requiredEntry(entries, MSG_TAG).getValue());
    this.unknownTag80 =
        BinUtils.deserializeByte(requiredEntry(entries, UNKNOWN_TAG_80_TAG).getValue());
  }

  private static PacketEntry requiredPosIdEntry(Map<Byte, PacketEntry> entries) {
    PacketEntry entry = entries.get(POS_ID_TAG);
    if (entry != null) {
      return entry;
    }
    return requiredEntry(entries, LEGACY_POS_ID_TAG);
  }

  private static PacketEntry requiredEntry(Map<Byte, PacketEntry> entries, byte tag) {
    PacketEntry entry = entries.get(tag);
    if (entry == null) {
      throw new IllegalArgumentException(
          String.format("Missing response packet entry tag 0x%02x", Byte.toUnsignedInt(tag)));
    }
    return entry;
  }

  public Packet toPacket() throws IOException {
    return new Packet()
        .addEntry(new PacketEntry(SEQUENCE_TAG, BinUtils.serializeNumber(this.seq, 2, false)))
        .addEntry(new PacketEntry(POS_ID_TAG, BinUtils.serializeNumber(this.posId, 4, true)))
        .addEntry(
            new PacketEntry(
                UNKNOWN_TAG_80_TAG, BinUtils.serializeNumber(this.unknownTag80, 1, false)))
        .addEntry(new PacketEntry(MSG_TAG, msg.serialize()));
  }
}
