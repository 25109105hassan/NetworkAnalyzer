import java.net.*;

public class PortScanner {
    public interface Listener {
        void onOpenPort(PortResult result);
        void onProgress(int completed, int total);
    }

    public int scan(String host, int firstPort, int lastPort, int timeoutMs, Listener listener)
            throws Exception {
        InetAddress address = InetAddress.getByName(host);
        if (!(address instanceof Inet4Address)) {
            throw new IllegalArgumentException("Please use an IPv4 address.");
        }

        int total = lastPort - firstPort + 1;
        int openCount = 0;
        for (int port = firstPort; port <= lastPort; port++) {
            long start = System.currentTimeMillis();
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(address, port), timeoutMs);
                long elapsed = System.currentTimeMillis() - start;
                openCount++;
                listener.onOpenPort(new PortResult(host, port,
                        NetworkUtils.serviceName(port), "OPEN", elapsed));
            } catch (Exception ignored) {
                // A failed TCP connection is reported as not-open; it may be closed or filtered.
            }
            listener.onProgress(port - firstPort + 1, total);
        }
        return openCount;
    }
}
