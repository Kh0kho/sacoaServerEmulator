package ge.azry.sacoalib.card;

import java.io.IOException;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.NonNull;

public class CardDataDecoder {
  private static final String ALPHABET = "PC2VH90ZQY1FNOG8DE63BWRIJ4MKL7AXT5SU";
  private static final Map<Character, Integer> ALPHABET_INDEX_MAP =
      IntStream.range(0, ALPHABET.length())
          .boxed()
          .collect(Collectors.toMap(ALPHABET::charAt, i -> i));
  private static final int MOD = 36;

  public static CardData decodeCardData(
      byte @NonNull [] cardDataBlock, byte @NonNull [] cardNumberBlock) throws IOException {
    CardData cardData = decodeCardDataBlock(cardDataBlock);
    String cardNumber = decodeCardNumberBlock(cardNumberBlock);

    long cardNumberValue;
    try {
      cardNumberValue = Long.parseLong(cardNumber);
    } catch (NumberFormatException e) {
      throw new IOException("Card number is not a valid number", e);
    }

    if (cardData.getId() != cardNumberValue) {
      throw new IOException("Card ID does not match card number");
    }

    return cardData;
  }

  public static CardData decodeCardDataBlock(byte @NonNull [] blockData) throws IOException {
    blockData = trimTrailingZeros(blockData);

    for (byte b : blockData) {
      if (!ALPHABET_INDEX_MAP.containsKey((char) b)) {
        throw new IOException("Invalid character in encoded card data: " + (char) b);
      }
    }

    String encodedCardData = new String(blockData);

    if (encodedCardData.length() == 12) {
      encodedCardData = encodedCardData.substring(0, 10);
    }

    if (encodedCardData.length() != 10) {
      throw new IOException("Card number has invalid length");
    }

    String prefix = encodedCardData.substring(0, 2);

    String shuffled =
        encodedCardData.substring(4, 7)
            + encodedCardData.charAt(3)
            + encodedCardData.charAt(7)
            + encodedCardData.charAt(2);

    // 36^6 exceeds Integer.MAX_VALUE: accumulate in a long and range-check, so
    // foreign card content cannot overflow into a negative checksum index
    long cardNumber = 0;
    for (char c : shuffled.toCharArray()) {
      cardNumber *= MOD;
      cardNumber += ALPHABET_INDEX_MAP.get(c);
    }
    if (cardNumber > Integer.MAX_VALUE) {
      throw new IOException("Card number out of range: " + cardNumber);
    }

    String checksum = encodedCardData.substring(encodedCardData.length() - 2);

    int r1 = (int) (cardNumber % 7);
    int r2 = (int) (cardNumber % 11);
    String calculatedChecksum = String.valueOf(ALPHABET.charAt(r1)) + ALPHABET.charAt(r2);

    if (!calculatedChecksum.equals(checksum)) {
      throw new IOException("Checksums do not match");
    }

    return new CardData((int) cardNumber, prefix);
  }

  public static String decodeCardNumberBlock(byte @NonNull [] blockData) throws IOException {
    blockData = trimTrailingZeros(blockData);
    String blockString = new String(blockData);

    if (!LuhnValidator.isValid(blockString)) {
      throw new IOException("Invalid card number check digit");
    }

    return blockString.substring(0, blockString.length() - 1);
  }

  private static byte[] trimTrailingZeros(byte @NonNull [] encodedCardDataBytes) {
    int endIndex = encodedCardDataBytes.length;
    while (endIndex > 0 && encodedCardDataBytes[endIndex - 1] == 0) {
      endIndex--;
    }
    return Arrays.copyOfRange(encodedCardDataBytes, 0, endIndex);
  }
}
