package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.IOException;

public class GetAttractionRequestMessageContent implements BinarySerializable {
  @Override
  public byte[] serialize() throws IOException {
    return new byte[0];
  }
}
