package ge.azry.sacoalib.server;

public interface ServerEventListener {
  void onStart(String hostname, int port);

  void onConnected(String clientAddress, int clientPort);

  void onConnectionClosed(String clientAddress, int clientPort);

  void onPacketReceived(byte[] packetData);

  void onPacketSent(byte[] packetData);

  void onException(Exception e);
}
