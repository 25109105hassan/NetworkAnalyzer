import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ReportExporter {
    public void exportCsv(File file, String target, List<PortResult> results) throws IOException {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.println("Scan Date,Target IP,Port,Service,Status,Response Time (ms)");
            String date = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            for (PortResult r : results) {
                out.printf("\"%s\",\"%s\",%d,\"%s\",\"%s\",%d%n",
                        date, target, r.getPort(), r.getService(), r.getStatus(), r.getResponseMs());
            }
        }
    }

    public void exportTxt(File file, String target, List<PortResult> results) throws IOException {
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            out.println("NETGUARD NETWORK ANALYZER REPORT");
            out.println("Generated: " + LocalDateTime.now());
            out.println("Target IP: " + target);
            out.println("Open TCP ports: " + results.size());
            out.println("-----------------------------------------------");
            for (PortResult r : results) {
                out.printf("Port: %d | Service: %s | Status: %s | Response: %d ms%n",
                        r.getPort(), r.getService(), r.getStatus(), r.getResponseMs());
            }
            out.println("-----------------------------------------------");
            out.println("Note: Ports not listed did not accept a TCP connection during this scan.");
        }
    }
}
