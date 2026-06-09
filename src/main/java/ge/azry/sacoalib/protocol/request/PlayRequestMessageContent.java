package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@AllArgsConstructor
@Builder
public class PlayRequestMessageContent implements BinarySerializable {
  private int cardId;
  private short unknownValue1;
  private int prevCardId;
  private byte[] unknownValue2;
  private byte transactionId;

  public PlayRequestMessageContent(byte[] data) {
    this.cardId = BinUtils.deserializeInt(Arrays.copyOfRange(data, 0, 4), true);
    this.unknownValue1 = BinUtils.deserializeShort(Arrays.copyOfRange(data, 4, 6), true);
    this.prevCardId = BinUtils.deserializeInt(Arrays.copyOfRange(data, 6, 10), true);
    this.unknownValue2 = Arrays.copyOfRange(data, 10, 22);
    this.transactionId = data[22];
  }

  @Override
  public byte[] serialize() throws IOException {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    baos.write(BinUtils.serializeInt(cardId, true));
    baos.write(BinUtils.serializeShort(this.unknownValue1, true));
    baos.write(BinUtils.serializeInt(prevCardId, true));
    baos.write(this.unknownValue2);
    baos.write(BinUtils.serializeByte(transactionId));
    return baos.toByteArray();
  }
}
