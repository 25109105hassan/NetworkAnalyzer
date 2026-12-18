import java.net.*;
import java.util.Enumeration;

public final class NetworkUtils {
    private NetworkUtils() { }

    public static boolean isValidIPv4(String value) {
        if (value == null || !value.matches("(\\d{1,3}\\.){3}\\d{1,3}")) return false;
        String[] parts = value.split("\\.");
        for (String part : parts) {
            try {
                int n = Integer.parseInt(part);
                if (n < 0 || n > 255) return false;
            } catch (NumberFormatException ex) {
                return false;
            }
        }
        return true;
    }

    public static String getLocalIPv4() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) { }
        return "Not detected";
    }

    public static String serviceName(int port) {
        switch (port) {
            case 20: return "FTP-Data";
            case 21: return "FTP";
            case 22: return "SSH";
            case 23: return "Telnet";
            case 25: return "SMTP";
            case 53: return "DNS";
            case 67: return "DHCP";
            case 68: return "DHCP";
            case 80: return "HTTP";
            case 110: return "POP3";
            case 123: return "NTP";
            case 135: return "MS-RPC";
            case 139: return "NetBIOS";
            case 143: return "IMAP";
            case 443: return "HTTPS";
            case 445: return "SMB";
            case 3306: return "MySQL";
            case 3389: return "RDP";
            case 5432: return "PostgreSQL";
            case 5900: return "VNC";
            case 8080: return "HTTP-Alt";
            case 8443: return "HTTPS-Alt";
            default: return "Unknown";
        }
    }
}
