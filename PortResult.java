public class PortResult {
    private final String host;
    private final int port;
    private final String service;
    private final String status;
    private final long responseMs;

    public PortResult(String host, int port, String service, String status, long responseMs) {
        this.host = host;
        this.port = port;
        this.service = service;
        this.status = status;
        this.responseMs = responseMs;
    }

    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getService() { return service; }
    public String getStatus() { return status; }
    public long getResponseMs() { return responseMs; }
}
