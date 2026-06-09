package ge.azry.sacoalib.server;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.protocol.MessageOp;
import ge.azry.sacoalib.protocol.request.RequestMessage;
import ge.azry.sacoalib.protocol.response.ResponseMessage;
import java.util.Map;

public class EmulatedResponseMessageGenerator {
  private static final Map<MessageOp, String> EMULATED_CONTENT =
      Map.of(
          MessageOp.HEARTBEAT, "0601019901ffffffffffffffffffffffffffffffffffffffffffffff",
          MessageOp.LOGIN_START, "06ffffffffffffffffffffffffffffffffffffffffffffffffffffff",
          MessageOp.UPDATE_FILES, "06ae3b28950b9769b2554826ed079b1c9f00000324ffffffffffffff",
          MessageOp.GET_ATTRACTION, "068f4f03024678ffffffffffffffffffffffffffffffffffffffffff",
          MessageOp.LOGIN_FINISH, "06ffffffffffffffffffffffffffffffffffffffffffffffffffffff",
          MessageOp.PLAY, "8a8301038401488ec0010101f40000ffffffffffffffffffffffffff");

  public ResponseMessage generate(RequestMessage requestMessage) {
    if (requestMessage == null) {
      throw new IllegalArgumentException("Request message cannot be null");
    }

    if (!EMULATED_CONTENT.containsKey(requestMessage.getOp())) {
      throw new IllegalArgumentException("Unsupported operation: " + requestMessage.getOp());
    }

    return ResponseMessage.builder()
        .op(requestMessage.getOp())
        .seq(requestMessage.getSeq())
        .content(BinUtils.hexStringToByteArray(EMULATED_CONTENT.get(requestMessage.getOp())))
        .build();
  }
}
