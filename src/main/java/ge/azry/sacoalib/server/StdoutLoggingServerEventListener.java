package ge.azry.sacoalib.server;

import java.util.HexFormat;

public class StdoutLoggingServerEventListener implements ServerEventListener {
  @Override
  public void onStart(String hostname, int port) {
    System.out.println("Server started on " + hostname + ":" + port);
  }

  @Override
  public void onConnected(String clientAddress, int clientPort) {
    System.out.println("Client connected: " + clientAddress + ":" + clientPort);
  }

  @Override
  public void onConnectionClosed(String clientAddress, int clientPort) {
    System.out.println("Client disconnected: " + clientAddress + ":" + clientPort);
  }

  @Override
  public void onPacketReceived(byte[] packetData) {
    System.out.println("Packet received: " + HexFormat.of().formatHex(packetData));
  }

  @Override
  public void onPacketSent(byte[] packetData) {
    System.out.println("Packet sent: " + HexFormat.of().formatHex(packetData));
  }

  @SuppressWarnings("CallToPrintStackTrace")
  @Override
  public void onException(Exception e) {
    System.err.println("Exception occurred: \n" + e);
    e.printStackTrace();
  }
}
