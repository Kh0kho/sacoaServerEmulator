package ge.azry.sacoalib.protocol.response;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.Crc16XModem;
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
public class ResponseMessage {
  private MessageOp op;
  private byte[] content;
  private byte seq;

  public ResponseMessage(byte[] responseMessageBytes) {
    if (responseMessageBytes.length != 0x20) {
      throw new IllegalArgumentException(
          "Response message must be 32 bytes long, but got: " + responseMessageBytes.length);
    }

    this.op = MessageOp.fromResponseByte(responseMessageBytes[0]);
    this.content = Arrays.copyOfRange(responseMessageBytes, 1, 29);
    this.seq = responseMessageBytes[29];
  }

  public byte[] serialize() throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    baos.write(BinUtils.serializeByte(op.getResponseOpByte()));
    baos.write(content);
    baos.write(BinUtils.serializeByte(seq));

    byte[] soFar = baos.toByteArray();
    short crc = Crc16XModem.calculateCRC(soFar);
    baos.write(BinUtils.serializeShort(crc, true));
    return baos.toByteArray();
  }
}
