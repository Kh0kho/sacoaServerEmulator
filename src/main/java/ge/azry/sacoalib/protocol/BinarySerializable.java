package ge.azry.sacoalib.protocol;

import java.io.IOException;

public interface BinarySerializable {
  byte[] serialize() throws IOException;
}
