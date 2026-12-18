import java.io.*;
import java.util.regex.*;

public class PingTester {
    public static class PingResult {
        public final boolean reachable;
        public final String latency;
        public final String details;
        public PingResult(boolean reachable, String latency, String details) {
            this.reachable = reachable;
            this.latency = latency;
            this.details = details;
        }
    }

    public PingResult ping(String host) {
        try {
            Process process = new ProcessBuilder("ping", "-n", "1", "-w", "2000", host)
                    .redirectErrorStream(true).start();
            StringBuilder output = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) output.append(line).append("\n");
            int exit = process.waitFor();
            String text = output.toString();
            Matcher matcher = Pattern.compile("time[=<]([0-9]+)ms", Pattern.CASE_INSENSITIVE)
                    .matcher(text);
            String latency = matcher.find() ? matcher.group(1) + " ms"
                    : (text.toLowerCase().contains("time<1ms") ? "<1 ms" : "N/A");
            boolean ok = exit == 0;
            return new PingResult(ok, latency,
                    ok ? "Host responded to ICMP echo request." :
                            "No reply received. Host may be offline or ICMP may be blocked.");
        } catch (Exception ex) {
            return new PingResult(false, "N/A", "Ping failed: " + ex.getMessage());
        }
    }
}
