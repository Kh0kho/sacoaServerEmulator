package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.protocol.BinarySerializable;
import java.io.IOException;
import lombok.Data;
import lombok.NonNull;

@Data
public class UpdateFilesRequestMessageContent implements BinarySerializable {
  private @NonNull String fileName;

  @Override
  public byte[] serialize() throws IOException {
    return fileName.getBytes();
  }
}
