package ge.azry.sacoalib;

import java.util.Locale;

public class BinUtils {
  public static byte[] serializeNumber(long number, int size, boolean isBigEndian) {
    if (size < 1 || size > 8) {
      throw new IllegalArgumentException("Size must be between 1 and 8 bytes.");
    }

    byte[] result = new byte[size];

    for (int i = 0; i < size; i++) {
      int shift = isBigEndian ? (size - 1 - i) * 8 : i * 8;
      result[i] = (byte) ((number >> shift) & 0xFF);
    }

    return result;
  }

  public static byte[] serializeByte(byte number) {
    return new byte[] {number};
  }

  public static byte[] serializeShort(short number, boolean isBigEndian) {
    return serializeNumber(number, 2, isBigEndian);
  }

  public static byte[] serializeInt(int number, boolean isBigEndian) {
    return serializeNumber(number, 4, isBigEndian);
  }

  public static long deserializeNumber(byte[] numberBytes, boolean isBigEndian) {
    if (numberBytes == null || numberBytes.length == 0) {
      throw new IllegalArgumentException("Number bytes cannot be null or empty.");
    }
    if (numberBytes.length > 8) {
      throw new IllegalArgumentException("Number bytes length cannot exceed 8 bytes.");
    }

    long result = 0;
    for (int i = 0; i < numberBytes.length; i++) {
      int shift = isBigEndian ? (numberBytes.length - 1 - i) * 8 : i * 8;
      result |= ((long) (numberBytes[i] & 0xFF)) << shift;
    }
    return result;
  }

  public static byte deserializeByte(byte[] numberBytes) {
    if (numberBytes == null || numberBytes.length != 1) {
      throw new IllegalArgumentException("Number bytes must be exactly 1 byte long.");
    }
    return numberBytes[0];
  }

  public static short deserializeShort(byte[] numberBytes, boolean isBigEndian) {
    if (numberBytes == null || numberBytes.length != 2) {
      throw new IllegalArgumentException("Number bytes must be exactly 2 bytes long.");
    }
    return (short) deserializeNumber(numberBytes, isBigEndian);
  }

  public static int deserializeInt(byte[] numberBytes, boolean isBigEndian) {
    if (numberBytes == null || numberBytes.length != 4) {
      throw new IllegalArgumentException("Number bytes must be exactly 4 bytes long.");
    }
    return (int) deserializeNumber(numberBytes, isBigEndian);
  }

  public static byte[] serializeIp(String ip) {
    String[] parts = ip.split("\\.");
    if (parts.length != 4) {
      throw new IllegalArgumentException("IP address must be in IPv4 format");
    }

    byte[] result = new byte[4];
    for (int i = 0; i < 4; i++) {
      int octet = Integer.parseInt(parts[i]);
      if (octet < 0 || octet > 255) {
        throw new IllegalArgumentException("Invalid IP octet: " + parts[i]);
      }
      result[i] = (byte) octet;
    }

    return result;
  }

  public static String deserializeIp(byte[] ipBytes) {
    if (ipBytes == null || ipBytes.length != 4) {
      throw new IllegalArgumentException("IP bytes must be exactly 4 bytes long.");
    }
    return String.format(
        Locale.getDefault(),
        "%d.%d.%d.%d",
        Byte.toUnsignedInt(ipBytes[0]),
        Byte.toUnsignedInt(ipBytes[1]),
        Byte.toUnsignedInt(ipBytes[2]),
        Byte.toUnsignedInt(ipBytes[3]));
  }

  public static byte[] serializeMac(String mac) {
    if (mac == null || mac.isEmpty()) {
      throw new IllegalArgumentException("MAC address cannot be null or empty");
    }

    if (mac.length() != 17) {
      throw new IllegalArgumentException(
          "MAC address must be 17 characters long (e.g., 00:1A:2B:3C:4D:5E)");
    }

    String[] hex = mac.split("[:\\-]");
    if (hex.length != 6) {
      throw new IllegalArgumentException("Invalid MAC address format");
    }

    byte[] macBytes = new byte[6];
    for (int i = 0; i < 6; i++) {
      macBytes[i] = (byte) Integer.parseInt(hex[i], 16);
    }
    return macBytes;
  }

  public static String deserializeMac(byte[] macBytes) {
    if (macBytes.length != 6) {
      throw new IllegalArgumentException("MAC address must be 6 bytes");
    }

    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < macBytes.length; i++) {
      sb.append(String.format("%02X", macBytes[i]));
      if (i < macBytes.length - 1) {
        sb.append(":");
      }
    }
    return sb.toString();
  }

  public static byte[] hexStringToByteArray(String s) {
    if (s.length() % 2 != 0) {
      throw new IllegalArgumentException("Hex string must have an even length");
    }

    int len = s.length();
    byte[] data = new byte[len / 2];

    for (int i = 0; i < len; i += 2) {
      int first = Character.digit(s.charAt(i), 16);
      int second = Character.digit(s.charAt(i + 1), 16);

      if (first == -1 || second == -1) {
        throw new IllegalArgumentException("Invalid hex digit: " + s.substring(i, i + 2));
      }

      data[i / 2] = (byte) ((first << 4) + second);
    }

    return data;
  }

  public static byte[] rpad(byte[] data, int length, byte padByte) {
    if (data.length > length) {
      throw new IllegalArgumentException(
          "Data length exceeds specified length: " + data.length + " > " + length);
    }
    byte[] paddedData = new byte[length];
    System.arraycopy(data, 0, paddedData, 0, data.length);
    for (int i = data.length; i < length; i++) {
      paddedData[i] = padByte;
    }
    return paddedData;
  }

  public static String parseAsciiString(byte[] data) {
    if (data == null || data.length == 0) {
      return "";
    }
    StringBuilder sb = new StringBuilder(data.length);
    for (byte b : data) {
      if (b == 0) {
        break;
      }
      if (b < 0) {
        throw new IllegalArgumentException("Byte value out of ASCII range: " + b);
      }
      sb.append((char) b);
    }
    return sb.toString();
  }
}
