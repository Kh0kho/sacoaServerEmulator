package ge.azry.sacoalib.protocol.response;

import ge.azry.sacoalib.BinUtils;
import java.io.IOException;
import java.util.Arrays;
import lombok.Data;

@Data
public class GetAttractionResult {
  private byte screenNumber;
  private byte screenState;
  private int displayedNumberDecimalPlaces;
  private long displayedNumber;

  public GetAttractionResult(Response response) throws IOException {
    this(response.getMsg().getContent());
  }

  public GetAttractionResult(byte[] payload) throws IOException {
    if (payload.length < 7) {
      throw new IllegalArgumentException("Payload too short for GetAttractionResult");
    }
    this.screenNumber = payload[2];
    this.screenState = payload[3];
    this.displayedNumberDecimalPlaces = payload[5] & 0x3;
    int displayedNumberLength = (payload[5] & 0xff) >>> 6;
    if (payload.length < 6 + displayedNumberLength) {
      throw new IllegalArgumentException(
          "Payload too short for displayed number in GetAttractionResult");
    }

    if (displayedNumberLength > 0) {
      byte[] displayedNumberBytes = Arrays.copyOfRange(payload, 6, 6 + displayedNumberLength);
      this.displayedNumber = BinUtils.deserializeNumber(displayedNumberBytes, true);
    } else {
      throw new IOException(
          "Missing displayed number in GetAttractionResult payload: possible host communication error");
    }
  }
}
