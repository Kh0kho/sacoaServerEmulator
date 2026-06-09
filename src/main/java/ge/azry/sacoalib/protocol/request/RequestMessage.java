package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.Crc16XModem;
import ge.azry.sacoalib.protocol.BinarySerializable;
import ge.azry.sacoalib.protocol.MessageOp;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class RequestMessage {
  public static final int REQUEST_MESSAGE_CONTENT_LENGTH = 23;
  public static final byte REQUEST_MESSAGE_CONTENT_PADDING = (byte) 0xff;

  private static final byte CONSTANT_BYTE1 = (byte) 0xd0;
  private MessageOp op;
  private short posId;
  private byte unknownByte;
  private static final byte SEPARATOR = (byte) 0x7a; // Spark version?
  private BinarySerializable messageContent;
  private byte seq;

  // Does not validate CRC
  public RequestMessage(byte[] requestMessageBytes) {
    if (requestMessageBytes.length != 0x20) {
      throw new IllegalArgumentException(
          "Request message must be 32 bytes long, but got: " + requestMessageBytes.length);
    }

    this.op = MessageOp.fromRequestByte(requestMessageBytes[1]);
    this.posId = BinUtils.deserializeShort(Arrays.copyOfRange(requestMessageBytes, 2, 4), true);
    this.unknownByte = requestMessageBytes[4];
    this.messageContent =
        RequestMessageContentFactory.parseMessageContent(
            op, Arrays.copyOfRange(requestMessageBytes, 6, 29));
    this.seq = requestMessageBytes[29];
  }

  public byte[] serialize() throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    baos.write(BinUtils.serializeByte(CONSTANT_BYTE1));
    baos.write(BinUtils.serializeByte(op.getRequestOpByte()));
    baos.write(BinUtils.serializeShort(posId, true));
    baos.write(BinUtils.serializeByte(this.unknownByte));
    baos.write(BinUtils.serializeByte(SEPARATOR));
    baos.write(
        BinUtils.rpad(
            messageContent.serialize(),
            REQUEST_MESSAGE_CONTENT_LENGTH,
            REQUEST_MESSAGE_CONTENT_PADDING));
    baos.write(BinUtils.serializeByte(seq));

    byte[] soFar = baos.toByteArray();

    short crc = Crc16XModem.calculateCRC(soFar);
    baos.write(BinUtils.serializeShort(crc, true));
    return baos.toByteArray();
  }
}
