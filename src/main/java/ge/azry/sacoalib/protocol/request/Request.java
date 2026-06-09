package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.packet.Packet;
import ge.azry.sacoalib.protocol.packet.PacketEntry;
import java.io.IOException;
import java.util.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Request {
  public static final byte SEQUENCE_TAG = (byte) 0x94;
  public static final byte IP_TAG = (byte) 0x81;
  public static final byte PORT_TAG = (byte) 0x82;
  public static final byte POS_ID_TAG = (byte) 0x8b;
  public static final byte POS_ID_2_TAG = (byte) 0x8c;
  public static final byte UNKNOWN_TAG_80_TAG = (byte) 0x80;
  public static final byte MSG_TAG = (byte) 0x8a;

  private short sequenceId;
  private @NonNull String ip;
  private short port;
  private int posId;
  private @NonNull RequestMessage msg;
  private @Builder.Default byte unknownTag80 = (byte) 0x9f;

  public Request(Packet requestPacket) {
    Map<Byte, PacketEntry> entries = requestPacket.getEntries();
    this.sequenceId = BinUtils.deserializeShort(entries.get(SEQUENCE_TAG).getValue(), false);
    this.ip = BinUtils.deserializeIp(entries.get(IP_TAG).getValue());
    this.port = BinUtils.deserializeShort(entries.get(PORT_TAG).getValue(), true);
    this.posId = BinUtils.deserializeInt(entries.get(POS_ID_TAG).getValue(), true);
    this.msg = new RequestMessage(entries.get(MSG_TAG).getValue());
    this.unknownTag80 = BinUtils.deserializeByte(entries.get(UNKNOWN_TAG_80_TAG).getValue());
  }

  public Packet toPacket() throws IOException {
    return new Packet()
        .addEntry(
            new PacketEntry(SEQUENCE_TAG, BinUtils.serializeNumber(this.sequenceId, 2, false)))
        .addEntry(new PacketEntry(IP_TAG, BinUtils.serializeIp(ip)))
        .addEntry(new PacketEntry(PORT_TAG, BinUtils.serializeNumber(this.port, 2, true)))
        .addEntry(new PacketEntry(POS_ID_TAG, BinUtils.serializeNumber(this.posId, 4, true)))
        .addEntry(new PacketEntry(POS_ID_2_TAG, BinUtils.serializeNumber(this.posId, 4, true)))
        .addEntry(
            new PacketEntry(
                UNKNOWN_TAG_80_TAG, BinUtils.serializeNumber(this.unknownTag80, 1, false)))
        .addEntry(new PacketEntry(MSG_TAG, this.msg.serialize()));
  }
}
