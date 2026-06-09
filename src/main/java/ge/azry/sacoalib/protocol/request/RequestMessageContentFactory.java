package ge.azry.sacoalib.protocol.request;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.BinarySerializable;
import ge.azry.sacoalib.protocol.MessageOp;

public class RequestMessageContentFactory {
  public static BinarySerializable parseMessageContent(MessageOp opcode, byte[] data) {
    if (data.length != 23) {
      throw new IllegalArgumentException(
          "Play request message content must be 23 bytes long, but got: " + data.length);
    }

    return switch (opcode) {
      case HEARTBEAT -> new HeartbeatRequestMessageContent(data);
      case PLAY -> new PlayRequestMessageContent(data);
      case LOGIN_START -> new LoginStartRequestMessageContent(data);
      case UPDATE_FILES -> new UpdateFilesRequestMessageContent(BinUtils.parseAsciiString(data));
      case GET_ATTRACTION -> new GetAttractionRequestMessageContent();
      case LOGIN_FINISH -> new LoginFinishRequestMessageContent(data);
    };
  }
}
