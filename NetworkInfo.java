import java.net.*;
import java.io.*;
import java.util.*;

public class NetworkInfo {
    public static class AdapterInfo {
        public final String name, displayName, addresses, mac, status;
        public AdapterInfo(String name, String displayName, String addresses, String mac, String status) {
            this.name = name;
            this.displayName = displayName;
            this.addresses = addresses;
            this.mac = mac;
            this.status = status;
        }
    }

    public List<AdapterInfo> getAdapters() {
        List<AdapterInfo> list = new ArrayList<AdapterInfo>();
        try {
            Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
            while (all.hasMoreElements()) {
                NetworkInterface ni = all.nextElement();
                StringBuilder ips = new StringBuilder();
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    InetAddress address = ia.getAddress();
                    if (address instanceof Inet4Address) {
                        if (ips.length() > 0) ips.append(", ");
                        ips.append(address.getHostAddress()).append("/").append(ia.getNetworkPrefixLength());
                    }
                }
                byte[] hardware = ni.getHardwareAddress();
                String mac = formatMac(hardware);
                String status = ni.isUp() ? "UP" : "DOWN";
                list.add(new AdapterInfo(ni.getName(), ni.getDisplayName(),
                        ips.length() == 0 ? "No IPv4 address" : ips.toString(),
                        mac, status));
            }
        } catch (Exception ignored) { }
        return list;
    }

    public String getDefaultGateway() {
        String output = runCommand("route", "print", "-4");
        for (String line : output.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("0.0.0.0")) {
                String[] parts = trimmed.split("\\s+");
                if (parts.length >= 3 && NetworkUtils.isValidIPv4(parts[2])
                        && !"0.0.0.0".equals(parts[2])) return parts[2];
            }
        }
        return "Not detected";
    }

    public String getDnsServers() {
        String output = runCommand("ipconfig", "/all");
        List<String> servers = new ArrayList<String>();
        boolean readingDns = false;
        for (String line : output.split("\\R")) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.contains("dns servers")) {
                readingDns = true;
                String[] pieces = line.split(":");
                if (pieces.length > 1) addIPv4Tokens(pieces[1], servers);
                continue;
            }
            if (readingDns) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) break;
                if (trimmed.contains(":")) break;
                addIPv4Tokens(trimmed, servers);
            }
        }
        if (servers.isEmpty()) return "Not detected (check ipconfig /all)";
        return String.join(", ", new LinkedHashSet<String>(servers));
    }

    public String getPrimaryMac() {
        try {
            Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
            while (all.hasMoreElements()) {
                NetworkInterface ni = all.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getAddress() instanceof Inet4Address) {
                        String mac = formatMac(ni.getHardwareAddress());
                        if (!"Unavailable".equals(mac)) return mac;
                    }
                }
            }
        } catch (Exception ignored) { }
        return "Not detected";
    }

    public String getHostName() {
        try { return InetAddress.getLocalHost().getHostName(); }
        catch (Exception ex) { return "Not detected"; }
    }

    public String getSubnetMask() {
        try {
            String ip = NetworkUtils.getLocalIPv4();
            for (AdapterInfo adapter : getAdapters()) {
                if (adapter.addresses.startsWith(ip + "/")) {
                    String[] p = adapter.addresses.split("/");
                    int prefix = Integer.parseInt(p[1].split(",")[0]);
                    int mask = prefix == 0 ? 0 : (int)(0xFFFFFFFFL << (32 - prefix));
                    return ((mask >>> 24) & 255) + "." + ((mask >>> 16) & 255) + "."
                            + ((mask >>> 8) & 255) + "." + (mask & 255);
                }
            }
        } catch (Exception ignored) { }
        return "Not detected";
    }

    private void addIPv4Tokens(String text, List<String> output) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:\\d{1,3}\\.){3}\\d{1,3}").matcher(text);
        while (m.find()) {
            String candidate = m.group();
            if (NetworkUtils.isValidIPv4(candidate)) output.add(candidate);
        }
    }

    private String runCommand(String... command) {
        StringBuilder result = new StringBuilder();
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) result.append(line).append("\n");
            process.waitFor();
        } catch (Exception ignored) { }
        return result.toString();
    }

    private String formatMac(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "Unavailable";
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) value.append("-");
            value.append(String.format("%02X", bytes[i]));
        }
        return value.toString();
    }
}
