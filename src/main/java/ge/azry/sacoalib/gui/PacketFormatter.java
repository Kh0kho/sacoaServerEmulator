package ge.azry.sacoalib.gui;

import ge.azry.sacoalib.protocol.MessageOp;
import ge.azry.sacoalib.protocol.packet.Packet;
import ge.azry.sacoalib.protocol.request.*;
import ge.azry.sacoalib.protocol.response.*;

public class PacketFormatter {

    /** Parse a raw received (RX) packet and return a human-readable description. */
    public static String formatReceived(byte[] data) {
        try {
            Packet packet = new Packet(data);
            Request request = new Request(packet);
            RequestMessage msg = request.getMsg();
            MessageOp op = msg.getOp();

            StringBuilder sb = new StringBuilder();
            sb.append(opName(op));
            sb.append(" | posId=").append(request.getPosId());
            sb.append(" seq=").append(Byte.toUnsignedInt(msg.getSeq()));

            switch (op) {
                case HEARTBEAT, LOGIN_START, LOGIN_FINISH -> {
                    if (msg.getMessageContent() instanceof PosNetInfoRequestMessageContent info) {
                        sb.append(" | mac=").append(info.getMacAddress());
                        sb.append(" ip=").append(info.getIp());
                    }
                }
                case PLAY -> {
                    if (msg.getMessageContent() instanceof PlayRequestMessageContent play) {
                        sb.append(" | cardId=").append(play.getCardId());
                        if (play.getPrevCardId() != 0)
                            sb.append(" prevCard=").append(play.getPrevCardId());
                        sb.append(" txId=").append(Byte.toUnsignedInt(play.getTransactionId()));
                    }
                }
                case UPDATE_FILES -> {
                    if (msg.getMessageContent() instanceof UpdateFilesRequestMessageContent upd) {
                        sb.append(" | file=").append(upd.getFileName());
                    }
                }
                case GET_ATTRACTION -> { /* no content */ }
            }
            return sb.toString();
        } catch (Exception e) {
            return "(parse error: " + e.getMessage() + ") raw=" + hexPreview(data);
        }
    }

    /** Parse a raw sent (TX) packet and return a human-readable description. */
    public static String formatSent(byte[] data) {
        try {
            Packet packet = new Packet(data);
            Response response = new Response(packet);
            ResponseMessage msg = response.getMsg();
            MessageOp op = msg.getOp();

            StringBuilder sb = new StringBuilder();

            switch (op) {
                case GET_ATTRACTION -> {
                    GetAttractionResult r = new GetAttractionResult(response);
                    sb.append("GetAttraction");
                    sb.append(" | posId=").append(response.getPosId());
                    sb.append(" seq=").append(Byte.toUnsignedInt(msg.getSeq()));
                    sb.append(" | price=")
                      .append(formatDecimal(r.getDisplayedNumber(), r.getDisplayedNumberDecimalPlaces()));
                    sb.append(" screen=0x").append(String.format("%02x", r.getScreenNumber()));
                    sb.append(" state=0x").append(String.format("%02x", r.getScreenState()));
                }
                case PLAY -> {
                    PlayResult r = new PlayResult(response);
                    if (r.isPlayAllowed())        sb.append("Play ALLOWED");
                    else if (r.hasAmountToAdd())  sb.append("Play ADD_BALANCE");
                    else                          sb.append("Play DECLINED");

                    sb.append(" | posId=").append(response.getPosId());
                    sb.append(" seq=").append(Byte.toUnsignedInt(msg.getSeq()));

                    if (r.hasBalance()) {
                        sb.append(" | balance=")
                          .append(formatDecimal(r.getBalance(), r.getBalanceDecimalPlaces()));
                    } else if (r.hasAmountToAdd()) {
                        sb.append(" | addAmount=")
                          .append(formatDecimal(r.getAmountToAdd(), r.getAmountToAddDecimalPlaces()));
                    }
                    if (r.isPlayAllowed()) {
                        sb.append(" tickets=").append(Short.toUnsignedInt(r.getTicketsLimit()));
                    }
                }
                default -> {
                    sb.append(opName(op));
                    sb.append(" | posId=").append(response.getPosId());
                    sb.append(" seq=").append(Byte.toUnsignedInt(msg.getSeq()));
                }
            }
            return sb.toString();
        } catch (Exception e) {
            return "(parse error: " + e.getMessage() + ") raw=" + hexPreview(data);
        }
    }

    private static String opName(MessageOp op) {
        return switch (op) {
            case HEARTBEAT     -> "Heartbeat";
            case LOGIN_START   -> "LoginStart";
            case LOGIN_FINISH  -> "LoginFinish";
            case GET_ATTRACTION -> "GetAttraction";
            case PLAY          -> "Play";
            case UPDATE_FILES  -> "UpdateFiles";
        };
    }

    static String formatDecimal(long amount, int decimals) {
        if (decimals == 0) return Long.toString(amount);
        long factor = pow10(decimals);
        return (amount / factor) + "." + String.format("%0" + decimals + "d", amount % factor);
    }

    private static long pow10(int n) {
        long r = 1;
        for (int i = 0; i < n; i++) r *= 10;
        return r;
    }

    private static String hexPreview(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int limit = Math.min(data.length, 16);
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(' ');
            sb.append(String.format("%02x", data[i] & 0xFF));
        }
        if (data.length > limit) sb.append(" …");
        return sb.toString();
    }
}
