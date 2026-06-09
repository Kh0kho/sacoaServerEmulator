package ge.azry.sacoalib.pos;

import ge.azry.sacoalib.BinUtils;
import ge.azry.sacoalib.SequenceIdGenerator;
import ge.azry.sacoalib.protocol.MessageOp;
import ge.azry.sacoalib.protocol.packet.Packet;
import ge.azry.sacoalib.protocol.request.GetAttractionRequestMessageContent;
import ge.azry.sacoalib.protocol.request.HeartbeatRequestMessageContent;
import ge.azry.sacoalib.protocol.request.LoginFinishRequestMessageContent;
import ge.azry.sacoalib.protocol.request.LoginStartRequestMessageContent;
import ge.azry.sacoalib.protocol.request.PlayRequestMessageContent;
import ge.azry.sacoalib.protocol.request.Request;
import ge.azry.sacoalib.protocol.request.RequestMessage;
import ge.azry.sacoalib.protocol.request.UpdateFilesRequestMessageContent;
import ge.azry.sacoalib.protocol.response.GetAttractionResult;
import ge.azry.sacoalib.protocol.response.PlayResult;
import ge.azry.sacoalib.protocol.response.Response;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import javax.net.SocketFactory;
import lombok.RequiredArgsConstructor;

@SuppressWarnings("BusyWait")
@RequiredArgsConstructor
public class PosEmulator {
  private static final short PACKET_SEQUENCE_ID = 0x0001; // fixed value intentionally
  private static final int RETRY_DELAY_MS = 1000;
  private static final int RETRY_ATTEMPTS = 3;
  // LAN connects complete in milliseconds; a connect attempt that lost its SYN (TCP only
  // retransmits it after ~1 s) just counts as a failed attempt and the retry loop covers it,
  // keeping the worst case short
  private static final int CONNECT_TIMEOUT_MS = 1000;
  // reads stay tight: the Sacoa server answers on the LAN within tens of ms, and the
  // stale-response protection is tuned around this value
  private static final int READ_TIMEOUT_MS = 1000;
  private static final int HEADER_LENGTH = 4;
  private static final int LENGTH_BYTE_INDEX = 3;
  private static final String UNKNOWN_IP = "0.0.0.0";
  private static final String UNKNOWN_MAC = "00:00:00:00:00:00";

  private final SequenceIdGenerator sequenceGenerator = new SequenceIdGenerator(1, 0xff);
  private final SequenceIdGenerator transactionSequenceGenerator = new SequenceIdGenerator(1, 0xff);
  private final short posId;
  private final String serverHost;
  private final short serverPort;
  private final SocketFactory socketFactory;
  // bind every connection to the same local source port (> 0) so a reboot's SYN reuses the
  // server's stale half-open tuple and clears it; <= 0 = ephemeral port
  private final int localPort;
  private Integer previousCardId;
  private Socket socket;
  private InputStream serverInputStream;
  private OutputStream serverOutputStream;

  public synchronized void sendHeartbeat() throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();

    ensureConnected();
    HeartbeatRequestMessageContent messageContent =
        new HeartbeatRequestMessageContent(getLocalMacAddress(), getLocalIp());
    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.HEARTBEAT)
            .posId(posId)
            .unknownByte((byte) 0x32)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    sendMessage(message);
  }

  public synchronized void sendLoginStart() throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();

    ensureConnected();
    LoginStartRequestMessageContent messageContent =
        new LoginStartRequestMessageContent(getLocalMacAddress(), getLocalIp());
    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.LOGIN_START)
            .posId(posId)
            .unknownByte((byte) 0x00)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    sendMessage(message);
  }

  public synchronized void sendLoginFinish() throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();
    ensureConnected();
    LoginFinishRequestMessageContent messageContent =
        new LoginFinishRequestMessageContent(getLocalMacAddress(), getLocalIp());
    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.LOGIN_FINISH)
            .posId(posId)
            .unknownByte((byte) 0x00)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    sendMessage(message);
  }

  public synchronized void sendUpdateFiles() throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();

    UpdateFilesRequestMessageContent messageContent =
        new UpdateFilesRequestMessageContent("dir.md5");
    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.UPDATE_FILES)
            .posId(posId)
            .unknownByte((byte) 0x00)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    sendMessage(message);
  }

  public synchronized GetAttractionResult sendGetAttraction() throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();

    GetAttractionRequestMessageContent messageContent = new GetAttractionRequestMessageContent();

    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.GET_ATTRACTION)
            .posId(posId)
            .unknownByte((byte) 0x00)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    Response response = sendMessage(message);
    if (response.getMsg().getSeq() != message.getSeq()) {
      throw new IOException("Response sequence ID does not match request sequence ID");
    }
    try {
      return new GetAttractionResult(response);
    } catch (IllegalArgumentException e) {
      throw new IOException("Unexpected GET_ATTRACTION response content", e);
    }
  }

  public synchronized PlayResult sendPlayRequest(int cardId) throws IOException {
    byte sequenceId = (byte) sequenceGenerator.generate();
    byte transactionId = (byte) transactionSequenceGenerator.generate();

    PlayRequestMessageContent messageContent =
        PlayRequestMessageContent.builder()
            .cardId(cardId)
            .prevCardId(previousCardId != null ? previousCardId : 0)
            .transactionId(transactionId)
            .unknownValue1((short) 0x0101)
            .unknownValue2(BinUtils.hexStringToByteArray("000000000000000000000008"))
            .build();

    RequestMessage message =
        RequestMessage.builder()
            .op(MessageOp.PLAY)
            .posId(posId)
            .unknownByte((byte) 0xff)
            .messageContent(messageContent)
            .seq(sequenceId)
            .build();

    Response response = sendMessage(message);
    if (response.getMsg().getSeq() != message.getSeq()) {
      throw new IOException("Response sequence ID does not match request sequence ID");
    }
    PlayResult result;
    try {
      result = new PlayResult(response);
    } catch (IllegalArgumentException e) {
      throw new IOException("Unexpected PLAY response content", e);
    }
    previousCardId = cardId;
    return result;
  }

  private Response sendMessage(RequestMessage message) throws IOException {
    Request request =
        Request.builder()
            .sequenceId(PACKET_SEQUENCE_ID)
            .ip(serverHost)
            .port(serverPort)
            .posId(posId)
            .msg(message)
            .build();

    return sendRequest(request);
  }

  private Response sendRequest(Request request) throws IOException {
    byte[] payload = request.toPacket().serialize();

    ensureConnected();
    int currentAttempt = 1;
    while (true) {
      try {
        if (currentAttempt > 1) {
          reconnect();
        }

        serverOutputStream.write(payload);
        return readResponse();
      } catch (IOException e) {
        currentAttempt++;
        if (currentAttempt > RETRY_ATTEMPTS) {
          // the last connection may still have a request in flight; never let the
          // next exchange reuse it and read the stale response
          closeConnection();
          throw new IOException("Failed to send request after multiple attempts", e);
        }
        try {
          Thread.sleep(RETRY_DELAY_MS);
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
        }
      }
    }
  }

  private Response readResponse() throws IOException {
    ensureConnected();

    byte[] packetBytes;
    try {
      // prefix (2) + checksum (1) + length byte (1), then exactly `length` more
      // bytes (entries + suffix): a single read() may return a partial packet
      byte[] header = readExactly(HEADER_LENGTH);
      byte[] remainder = readExactly(Byte.toUnsignedInt(header[LENGTH_BYTE_INDEX]));
      packetBytes = new byte[header.length + remainder.length];
      System.arraycopy(header, 0, packetBytes, 0, header.length);
      System.arraycopy(remainder, 0, packetBytes, header.length, remainder.length);
    } catch (IOException e) {
      throw new IOException("Failed to read response from POS server", e);
    }

    try {
      Packet responsePacket = new Packet(packetBytes);
      return new Response(responsePacket);
    } catch (IllegalArgumentException e) {
      throw new IOException("Failed to parse response packet", e);
    }
  }

  private byte[] readExactly(int count) throws IOException {
    byte[] buffer = new byte[count];
    int offset = 0;
    while (offset < count) {
      int bytesRead = serverInputStream.read(buffer, offset, count - offset);
      if (bytesRead == -1) {
        throw new IOException("End of stream reached while reading response");
      }
      offset += bytesRead;
    }
    return buffer;
  }

  private void ensureConnected() throws IOException {
    int attemptsLeft = RETRY_ATTEMPTS;
    while (attemptsLeft > 0) {
      try {
        if (attemptsLeft == RETRY_ATTEMPTS) {
          createConnectionIfNotExists();
        } else {
          reconnect();
        }
        return;
      } catch (IOException e) {
        attemptsLeft--;
        if (attemptsLeft == 0) {
          throw new IOException("Connection to POS server failed after multiple attempts", e);
        }
        try {
          Thread.sleep(RETRY_DELAY_MS);
        } catch (InterruptedException ex) {
          Thread.currentThread().interrupt();
        }
      }
    }
  }

  private void createConnectionIfNotExists() throws IOException {
    if (socket == null || socket.isClosed() || !socket.isConnected()) {
      connect();
    }
  }

  /**
   * The IPv4 address of the interface this connection actually uses, or {@code 0.0.0.0} when not
   * connected (or not IPv4).
   */
  public synchronized String getLocalIp() {
    if (socket == null) {
      return UNKNOWN_IP;
    }
    InetAddress localAddress = socket.getLocalAddress();
    if (!(localAddress instanceof Inet4Address)) {
      return UNKNOWN_IP;
    }
    return localAddress.getHostAddress();
  }

  /**
   * The MAC address of the interface this connection actually uses. The platform may hide it
   * (loopback interfaces, unprivileged apps on Android 11+) — fall back to an all-zero MAC then;
   * the server identifies the POS by posId, which is part of every message header.
   */
  public synchronized String getLocalMacAddress() {
    if (socket == null) {
      return UNKNOWN_MAC;
    }
    try {
      NetworkInterface networkInterface =
          NetworkInterface.getByInetAddress(socket.getLocalAddress());
      byte[] hardwareAddress =
          networkInterface == null ? null : networkInterface.getHardwareAddress();
      if (hardwareAddress == null || hardwareAddress.length != 6) {
        return UNKNOWN_MAC;
      }
      return BinUtils.deserializeMac(hardwareAddress);
    } catch (SocketException e) {
      return UNKNOWN_MAC;
    }
  }

  private void closeConnection() {
    if (socket == null || socket.isClosed()) {
      return;
    }
    if (serverInputStream != null) {
      try {
        serverInputStream.close();
      } catch (IOException ignored) {
      }
      serverInputStream = null;
    }

    if (serverOutputStream != null) {
      try {
        serverOutputStream.close();
      } catch (IOException ignored) {
      }
      serverOutputStream = null;
    }

    try {
      // linger-0 (RST-close) is set at socket creation in connect()
      socket.close();
    } catch (IOException ignored) {
    }
    socket = null;
  }

  private void reconnect() throws IOException {
    closeConnection();
    connect();
  }

  private void connect() throws IOException {
    // release any previous socket first: a failed connect leaves the socket bound to the
    // fixed local port, and overwriting the field would leak that bind, failing every
    // further bind with "address already in use"
    closeConnection();
    socket = socketFactory.createSocket();
    try {
      // RST instead of FIN on every close — including the kernel's implicit close when the
      // process is killed. A FIN would park the fixed local port's tuple in TIME_WAIT
      // (~60 s), making every reconnect fail instantly with EADDRNOTAVAIL after a restart;
      // an RST leaves no TIME_WAIT and also clears the server's connection state at once.
      socket.setSoLinger(true, 0);
      socket.setSoTimeout(READ_TIMEOUT_MS);
      if (localPort > 0) {
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(localPort));
      }
      SocketAddress socketAddress = new InetSocketAddress(serverHost, serverPort);
      socket.connect(socketAddress, CONNECT_TIMEOUT_MS);
      serverInputStream = socket.getInputStream();
      serverOutputStream = socket.getOutputStream();
    } catch (IOException e) {
      closeConnection();
      throw e;
    }
  }
}
