package ge.azry.sacoalib;

public class TwosComplementChecksum {
  public static byte calculateChecksum(byte[] data) {
    int sum = 0;

    for (byte b : data) {
      sum += b;
      sum &= 0xff;
    }

    return (byte) (0x100 - sum);
  }
}
