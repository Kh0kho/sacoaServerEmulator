package ge.azry.sacoalib;

public class Crc16XModem {
  public static short calculateCRC(byte[] bytes) {
    int crc = 0x0000;
    int polynomial = 0x1021;

    for (byte b : bytes) {
      for (int i = 0; i < 8; i++) {
        boolean bit = ((b >> (7 - i) & 1) == 1);
        boolean c15 = ((crc >> 15 & 1) == 1);
        crc <<= 1;
        if (c15 ^ bit) {
          crc ^= polynomial;
        }
      }
    }

    crc &= 0xffff;
    return (short) crc;
  }
}
