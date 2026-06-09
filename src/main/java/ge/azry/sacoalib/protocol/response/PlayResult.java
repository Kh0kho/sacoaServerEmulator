package ge.azry.sacoalib.protocol.response;

import ge.azry.sacoalib.BinUtils;
import java.util.Arrays;
import lombok.Data;

@Data
public class PlayResult {
  private static final byte BALANCE_SCREEN_NUMBER = (byte) 0x83;
  private static final byte ADD_BALANCE_SCREEN_NUMBER = (byte) 0x8b;

  private byte
      screenNumber; // 0x83 - "Balance", 0x8b - "Please add...", 0x8c - "No more credits balance"
  private byte screenTime;
  private byte screenType;
  private int displayedNumberDecimalPlaces;
  private long displayedNumber;
  private Long balance;
  private int balanceDecimalPlaces;
  private Long amountToAdd;
  private int amountToAddDecimalPlaces;
  private boolean resetCounters;
  private boolean isTicketReal;
  private boolean retryPlayRequest;
  private boolean waitNewCardForBalance; // Logs "wait new card on balance"
  private boolean playAllowed;
  private int ticketMultiplier;
  private short ticketsLimit;
  private short totalTickets;

  public PlayResult(Response response) {
    this(response.getMsg().getContent());
  }

  public PlayResult(byte[] payload) {
    if (payload.length < 5) {
      throw new IllegalArgumentException(
          "Invalid PlayResult payload: too short, expected at least 5 bytes, got "
              + payload.length);
    }

    if (payload[0] != (byte) 0x8a) {
      throw new IllegalArgumentException(
          "Invalid PlayResult payload: expected 0x8a, got " + String.format("0x%02x", payload[0]));
    }

    this.screenNumber = payload[1];
    this.screenTime = payload[2];
    this.screenType = payload[3];
    this.displayedNumberDecimalPlaces = payload[4] & 0x3;
    int displayedNumberLength = (payload[4] & 0xff) >>> 6;

    int secondCmdStartIndex = indexOf(payload, (byte) 0x8e, 5);
    if (secondCmdStartIndex < 0) {
      throw new IllegalArgumentException("Invalid PlayResult payload: missing 0x8e command");
    }

    int displayedNumberEndIndex = 5 + displayedNumberLength;
    if (displayedNumberEndIndex > secondCmdStartIndex) {
      throw new IllegalArgumentException(
          "Invalid PlayResult payload: 0x8e command starts before displayed number ends");
    }

    if (displayedNumberLength > 0) {
      byte[] displayedNumberBytes = Arrays.copyOfRange(payload, 5, displayedNumberEndIndex);
      this.displayedNumber = BinUtils.deserializeNumber(displayedNumberBytes, true);
    }
    if (screenNumber == BALANCE_SCREEN_NUMBER && displayedNumberLength > 0) {
      this.balance = this.displayedNumber;
      this.balanceDecimalPlaces = this.displayedNumberDecimalPlaces;
    } else if (screenNumber == ADD_BALANCE_SCREEN_NUMBER && displayedNumberLength > 0) {
      this.amountToAdd = this.displayedNumber;
      this.amountToAddDecimalPlaces = this.displayedNumberDecimalPlaces;
    }

    int expectedLength = secondCmdStartIndex + 8;
    if (payload.length < expectedLength) {
      throw new IllegalArgumentException(
          "Invalid PlayResult payload: too short for 0x8e command, expected at least "
              + expectedLength
              + " bytes, got "
              + payload.length);
    }

    this.resetCounters = (payload[secondCmdStartIndex + 1] & 0x80) != 0;
    this.isTicketReal = (payload[secondCmdStartIndex + 1] & 0x40) != 0;
    this.retryPlayRequest = (payload[secondCmdStartIndex + 1] & 0x20) != 0;
    this.waitNewCardForBalance = (payload[secondCmdStartIndex + 1] & 0x01) != 0;
    this.playAllowed = (payload[secondCmdStartIndex + 2] & 0x01) != 0;
    this.ticketMultiplier = payload[secondCmdStartIndex + 3] & 0xff;
    byte[] ticketsLimitBytes =
        Arrays.copyOfRange(payload, secondCmdStartIndex + 4, secondCmdStartIndex + 6);
    byte[] totalTicketsBytes =
        Arrays.copyOfRange(payload, secondCmdStartIndex + 6, secondCmdStartIndex + 8);
    this.ticketsLimit = BinUtils.deserializeShort(ticketsLimitBytes, true);
    this.totalTickets = BinUtils.deserializeShort(totalTicketsBytes, true);
  }

  public boolean hasBalance() {
    return balance != null;
  }

  public boolean hasAmountToAdd() {
    return amountToAdd != null;
  }

  private static int indexOf(byte[] payload, byte value, int startIndex) {
    for (int i = startIndex; i < payload.length; i++) {
      if (payload[i] == value) {
        return i;
      }
    }
    return -1;
  }
}
