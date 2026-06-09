package ge.azry.sacoalib.protocol;

public enum MessageOp {
  HEARTBEAT((byte) 0xa0),
  LOGIN_START((byte) 0x92),
  UPDATE_FILES((byte) 0xe8),
  GET_ATTRACTION((byte) 0xa2),
  LOGIN_FINISH((byte) 0x94),
  PLAY((byte) 0x96);

  private final byte opByte;

  MessageOp(byte opByte) {
    this.opByte = opByte;
  }

  public byte getRequestOpByte() {
    return opByte;
  }

  public byte getResponseOpByte() {
    return (byte) (opByte + 1);
  }

  public static MessageOp fromRequestByte(byte b) {
    for (MessageOp code : values()) {
      if (code.getRequestOpByte() == b) {
        return code;
      }
    }
    throw new IllegalArgumentException("Unknown op code: " + b);
  }

  public static MessageOp fromResponseByte(byte b) {
    for (MessageOp code : values()) {
      if (code.getResponseOpByte() == b) {
        return code;
      }
    }
    throw new IllegalArgumentException("Unknown op code: " + b);
  }
}
