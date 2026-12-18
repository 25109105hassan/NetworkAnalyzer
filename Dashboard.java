import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Dashboard extends JPanel {
    private static final Color BG = new Color(14, 20, 32);
    private static final Color PANEL = new Color(25, 35, 52);
    private static final Color PANEL2 = new Color(31, 44, 64);
    private static final Color TEXT = new Color(230, 238, 248);
    private static final Color DARK_TEXT = new Color(14, 20, 32);
    private static final Color MUTED = new Color(155, 171, 192);
    private static final Color ACCENT = new Color(41, 178, 210);
    private static final Color GREEN = new Color(55, 190, 130);

    private final NetworkInfo networkInfo = new NetworkInfo();
    private final PortScanner portScanner = new PortScanner();
    private final PingTester pingTester = new PingTester();
    private final ReportExporter exporter = new ReportExporter();
    private final List<PortResult> scanResults = new ArrayList<PortResult>();

    private JLabel localIpValue, macValue, gatewayValue, dnsValue, hostValue, subnetValue;
    private JLabel scanStatus, pingStatus, pingLatency;
    private JTextField targetField, firstPortField, lastPortField, pingField;
    private JButton scanButton;
    private JProgressBar progressBar;
    private DefaultTableModel portModel;
    private JTable portTable;
    private NetworkChart chart;

    public Dashboard() {
        setLayout(new BorderLayout(0, 0));
        setBackground(BG);
        add(createHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        // Light tabs with dark text (selected tab is white, others light grey).
        tabs.setBackground(new Color(222, 228, 236));
        tabs.setForeground(DARK_TEXT);
        tabs.setOpaque(false);
        tabs.addTab("  Overview  ", createOverview());
        tabs.addTab("  TCP Port Scanner  ", createScannerPanel());
        tabs.addTab("  Ping Test  ", createPingPanel());
        tabs.addTab("  Reports  ", createReportsPanel());
        styleTabs(tabs);
        add(tabs, BorderLayout.CENTER);

        refreshNetworkInfo();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(10, 16, 27));
        header.setBorder(new EmptyBorder(18, 24, 18, 24));
        JLabel title = new JLabel("NETGUARD  /  NETWORK ANALYZER");
        title.setForeground(TEXT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        JLabel sub = new JLabel("NETWORK VISIBILITY  •  TCP DIAGNOSTICS  •  LOCAL MONITORING");
        sub.setForeground(MUTED);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 4));
        labels.setOpaque(false);
        labels.add(title);
        labels.add(sub);
        JLabel live = new JLabel("●  LOCAL TOOL");
        live.setForeground(GREEN);
        live.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.add(labels, BorderLayout.WEST);
        header.add(live, BorderLayout.EAST);
        return header;
    }

    private JPanel createOverview() {
        JPanel page = pagePanel();
        page.setLayout(new BorderLayout(12, 12));

        JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
        cards.setOpaque(false);
        localIpValue = valueLabel();
        macValue = valueLabel();
        hostValue = valueLabel();
        gatewayValue = valueLabel();
        subnetValue = valueLabel();
        dnsValue = valueLabel();
        cards.add(infoCard("LOCAL IPv4 ADDRESS", localIpValue));
        cards.add(infoCard("HOSTNAME", hostValue));
        cards.add(infoCard("MAC ADDRESS", macValue));
        cards.add(infoCard("DEFAULT GATEWAY", gatewayValue));
        cards.add(infoCard("SUBNET MASK", subnetValue));
        cards.add(infoCard("DNS SERVERS", dnsValue));

        JPanel lower = new JPanel(new BorderLayout(12, 12));
        lower.setOpaque(false);
        JPanel adapterPanel = sectionPanel("NETWORK INTERFACES");
        JButton refresh = smallButton("REFRESH INTERFACES");
        refresh.addActionListener(e -> refreshNetworkInfo());
        adapterPanel.add(refresh, BorderLayout.NORTH);
        JTextArea adapterText = new JTextArea();
        adapterText.setEditable(false);
        adapterText.setBackground(PANEL);
        adapterText.setForeground(TEXT);
        adapterText.setFont(new Font("Consolas", Font.PLAIN, 12));
        adapterText.setBorder(new EmptyBorder(10, 10, 10, 10));
        JScrollPane adapterScroll = new JScrollPane(adapterText);
        styleScroll(adapterScroll);
        adapterPanel.add(adapterScroll, BorderLayout.CENTER);
        lower.add(adapterPanel, BorderLayout.CENTER);

        chart = new NetworkChart();
        JPanel chartPanel = sectionPanel("SCAN SUMMARY");
        chartPanel.add(chart, BorderLayout.CENTER);
        lower.add(chartPanel, BorderLayout.EAST);
        chartPanel.setPreferredSize(new Dimension(300, 230));

        page.add(cards, BorderLayout.NORTH);
        page.add(lower, BorderLayout.CENTER);

        refresh.addActionListener(e -> {
            StringBuilder text = new StringBuilder();
            for (NetworkInfo.AdapterInfo a : networkInfo.getAdapters()) {
                text.append("Adapter: ").append(a.displayName).append("\n")
                    .append("Interface: ").append(a.name).append("\n")
                    .append("Status: ").append(a.status).append("\n")
                    .append("IPv4 / Prefix: ").append(a.addresses).append("\n")
                    .append("MAC: ").append(a.mac).append("\n")
                    .append("--------------------------------------\n");
            }
            adapterText.setText(text.length() == 0 ? "No network adapters found." : text.toString());
        });
        refresh.doClick();
        return page;
    }

    private JPanel createScannerPanel() {
        JPanel page = pagePanel();
        page.setLayout(new BorderLayout(10, 10));

        // Keep the section title in BorderLayout.NORTH and put the form in its own panel.
        // (Switching the section panel to GridBagLayout made the title overlap "Target IPv4".)
        JPanel controlsSection = sectionPanel("TCP PORT SCAN  |  ONLY SCAN SYSTEMS YOU OWN OR ARE AUTHORIZED TO TEST");
        JPanel controls = new JPanel(new GridBagLayout());
        controls.setOpaque(false);
        controlsSection.add(controls, BorderLayout.CENTER);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        targetField = new JTextField(NetworkUtils.getLocalIPv4(), 13);
        firstPortField = new JTextField("1", 5);
        lastPortField = new JTextField("1024", 5);
        scanButton = smallButton("START SCAN");
        JButton clear = smallButton("CLEAR");
        addField(controls, c, 0, "Target IPv4", targetField);
        addField(controls, c, 1, "Start port", firstPortField);
        addField(controls, c, 2, "End port", lastPortField);
        c.gridx = 6; c.gridy = 0; c.weightx = 0;
        controls.add(scanButton, c);
        c.gridx = 7;
        controls.add(clear, c);

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setForeground(ACCENT);
        progressBar.setBackground(PANEL2);
        c.gridx = 0; c.gridy = 1; c.gridwidth = 8; c.weightx = 1;
        controls.add(progressBar, c);

        String[] columns = {"Target IP", "Port", "Service", "Status", "Response (ms)"};
        portModel = new DefaultTableModel(columns, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };
        portTable = new JTable(portModel);
        styleTable(portTable);
        JScrollPane tableScroll = new JScrollPane(portTable);
        styleScroll(tableScroll);

        scanStatus = new JLabel("Ready. Enter an IPv4 address and port range.");
        scanStatus.setForeground(MUTED);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(scanStatus, BorderLayout.WEST);

        page.add(controlsSection, BorderLayout.NORTH);
        page.add(tableScroll, BorderLayout.CENTER);
        page.add(bottom, BorderLayout.SOUTH);

        scanButton.addActionListener(e -> startPortScan());
        clear.addActionListener(e -> {
            portModel.setRowCount(0);
            scanResults.clear();
            progressBar.setValue(0);
            scanStatus.setText("Results cleared.");
            updateScanSummary(0, 0);
        });
        return page;
    }

    private JPanel createPingPanel() {
        JPanel page = pagePanel();
        page.setLayout(new GridBagLayout());
        JPanel pingSection = sectionPanel("CONNECTIVITY TEST");
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        pingSection.add(panel, BorderLayout.CENTER);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(9, 8, 9, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        pingField = new JTextField(NetworkUtils.getLocalIPv4(), 20);
        JButton pingButton = smallButton("RUN PING");
        pingStatus = valueLabel();
        pingLatency = valueLabel();
        addField(panel, c, 0, "Target IPv4", pingField);
        c.gridx = 4; c.gridy = 0; c.weightx = 0;
        panel.add(pingButton, c);

        JLabel resultLbl = new JLabel("RESULT");
        resultLbl.setForeground(MUTED);
        c.gridx = 0; c.gridy = 1; c.gridwidth = 2;
        panel.add(resultLbl, c);

        c.gridx = 2; c.gridwidth = 3;
        panel.add(pingStatus, c);

        JLabel timeLbl = new JLabel("RESPONSE TIME");
        timeLbl.setForeground(MUTED);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2;
        panel.add(timeLbl, c);

        c.gridx = 2; c.gridwidth = 3;
        panel.add(pingLatency, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 5;
        JLabel note = new JLabel("Uses the Windows ping command (ICMP). A firewall may block ping replies.");
        note.setForeground(MUTED);
        panel.add(note, c);
        page.add(pingSection);
        pingButton.addActionListener(e -> runPing());
        return page;
    }

    private JPanel createReportsPanel() {
        JPanel page = pagePanel();
        page.setLayout(new GridBagLayout());
        JPanel panel = sectionPanel("EXPORT SCAN RESULTS");
        panel.setLayout(new GridLayout(0, 1, 10, 10));
        JLabel info = new JLabel("<html>Export the open TCP ports from the most recent scan.<br>"
                + "Run a scan first; then choose CSV for spreadsheets or TXT for a readable report.</html>");
        info.setForeground(TEXT);
        JButton csv = smallButton("EXPORT CSV");
        JButton txt = smallButton("EXPORT TXT");
        panel.add(info);
        panel.add(csv);
        panel.add(txt);
        page.add(panel);
        csv.addActionListener(e -> exportReport(true));
        txt.addActionListener(e -> exportReport(false));
        return page;
    }

    private void startPortScan() {
        String host = targetField.getText().trim();
        int first, last;
        if (!NetworkUtils.isValidIPv4(host)) {
            showError("Enter a valid IPv4 address, for example 192.168.1.10.");
            return;
        }
        try {
            first = Integer.parseInt(firstPortField.getText().trim());
            last = Integer.parseInt(lastPortField.getText().trim());
            if (first < 1 || last > 65535 || first > last || last - first > 4999) {
                showError("Use ports 1-65535. Start must be <= end. Maximum 5,000 ports per scan.");
                return;
            }
        } catch (NumberFormatException ex) {
            showError("Port values must be whole numbers.");
            return;
        }

        final String target = host;
        final int start = first, end = last;
        portModel.setRowCount(0);
        scanResults.clear();
        progressBar.setValue(0);
        progressBar.setMaximum(end - start + 1);
        scanButton.setEnabled(false);
        scanStatus.setText("Scanning " + target + " ...");

        SwingWorker<Integer, PortResult> worker = new SwingWorker<Integer, PortResult>() {
            protected Integer doInBackground() throws Exception {
                return portScanner.scan(target, start, end, 350, new PortScanner.Listener() {
                    public void onOpenPort(PortResult result) { publish(result); }
                    public void onProgress(int completed, int total) {
                        setProgress((int)(completed * 100.0 / total));
                    }
                });
            }
            protected void process(List<PortResult> chunks) {
                for (PortResult r : chunks) {
                    scanResults.add(r);
                    portModel.addRow(new Object[]{r.getHost(), r.getPort(), r.getService(),
                            r.getStatus(), r.getResponseMs()});
                }
            }
            protected void done() {
                try {
                    int open = get();
                    scanStatus.setText("Scan complete. Open TCP ports: " + open
                            + " | Ports checked: " + (end - start + 1));
                    updateScanSummary(open, end - start + 1);
                } catch (Exception ex) {
                    scanStatus.setText("Scan failed: " + ex.getMessage());
                }
                scanButton.setEnabled(true);
            }
        };
        worker.addPropertyChangeListener(event -> {
            if ("progress".equals(event.getPropertyName())) {
                progressBar.setValue((Integer) event.getNewValue());
            }
        });
        worker.execute();
    }

    private void runPing() {
        String host = pingField.getText().trim();
        if (!NetworkUtils.isValidIPv4(host)) {
            showError("Enter a valid IPv4 address.");
            return;
        }
        pingStatus.setText("Testing...");
        pingLatency.setText("--");
        new SwingWorker<PingTester.PingResult, Void>() {
            protected PingTester.PingResult doInBackground() { return pingTester.ping(host); }
            protected void done() {
                try {
                    PingTester.PingResult r = get();
                    pingStatus.setText(r.reachable ? "REACHABLE — " + r.details : "NO REPLY — " + r.details);
                    pingStatus.setForeground(r.reachable ? GREEN : new Color(255, 170, 90));
                    pingLatency.setText(r.latency);
                } catch (Exception ex) {
                    pingStatus.setText("Ping test failed.");
                }
            }
        }.execute();
    }

    private void exportReport(boolean csv) {
        if (scanResults.isEmpty()) {
            showError("No open-port results to export. Run a scan first.");
            return;
        }
        JFileChooser chooser = new JFileChooser(new File("reports"));
        chooser.setSelectedFile(new File("network-scan-" + System.currentTimeMillis()
                + (csv ? ".csv" : ".txt")));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            if (csv) exporter.exportCsv(chooser.getSelectedFile(), targetField.getText().trim(), scanResults);
            else exporter.exportTxt(chooser.getSelectedFile(), targetField.getText().trim(), scanResults);
            JOptionPane.showMessageDialog(this, "Report saved:\n" + chooser.getSelectedFile(),
                    "Export complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            showError("Could not save report: " + ex.getMessage());
        }
    }

    private void refreshNetworkInfo() {
        String ip = NetworkUtils.getLocalIPv4();
        localIpValue.setText(ip);
        hostValue.setText(networkInfo.getHostName());
        gatewayValue.setText(networkInfo.getDefaultGateway());
        subnetValue.setText(networkInfo.getSubnetMask());
        dnsValue.setText(networkInfo.getDnsServers());
        macValue.setText(networkInfo.getPrimaryMac());
    }

    private void updateScanSummary(int open, int scanned) {
        if (chart != null) chart.setCounts(open, scanned);
    }

    private JPanel pagePanel() {
        JPanel p = new JPanel();
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(16, 18, 16, 18));
        return p;
    }

    private JPanel sectionPanel(String title) {
        JPanel p = new JPanel(new BorderLayout(8, 10));
        p.setBackground(PANEL);
        p.setBorder(new CompoundBorder(new LineBorder(new Color(48, 66, 91)),
                new EmptyBorder(14, 14, 14, 14)));
        JLabel label = new JLabel(title);
        label.setForeground(ACCENT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        p.add(label, BorderLayout.NORTH);
        return p;
    }

    private JPanel infoCard(String title, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(5, 9));
        p.setBackground(PANEL);
        p.setBorder(new CompoundBorder(new LineBorder(new Color(48, 66, 91)),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel t = new JLabel(title);
        t.setForeground(MUTED);
        t.setFont(new Font("Segoe UI", Font.BOLD, 10));
        p.add(t, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    private JLabel valueLabel() {
        JLabel l = new JLabel("--");
        l.setForeground(TEXT);
        l.setFont(new Font("Segoe UI", Font.BOLD, 15));
        return l;
    }

    private JButton smallButton(String text) {
        JButton b = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(new Color(20, 28, 40));
                } else if (getModel().isPressed()) {
                    g2.setColor(new Color(8, 14, 24));
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(22, 36, 58));
                } else {
                    g2.setColor(new Color(12, 20, 34));
                }
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setBorder(new CompoundBorder(
                new LineBorder(ACCENT, 1),
                new EmptyBorder(8, 13, 8, 13)
        ));
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        return b;
    }

    private void addField(JPanel panel, GridBagConstraints c, int index, String label, JTextField field) {
        c.gridx = index * 2; c.gridy = 0; c.gridwidth = 1; c.weightx = 0;
        JLabel l = new JLabel(label);
        l.setForeground(MUTED);
        panel.add(l, c);
        c.gridx = index * 2 + 1; c.weightx = 1;
        field.setBackground(PANEL2);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setSelectionColor(new Color(39, 92, 116));
        field.setSelectedTextColor(Color.WHITE);
        field.setBorder(new CompoundBorder(new LineBorder(new Color(65, 83, 108)),
                new EmptyBorder(7, 8, 7, 8)));
        panel.add(field, c);
    }

    private void styleTable(JTable table) {
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setGridColor(new Color(48, 66, 91));
        table.setRowHeight(27);
        table.setSelectionBackground(new Color(39, 92, 116));
        table.setSelectionForeground(Color.WHITE);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setFillsViewportHeight(true);
        javax.swing.table.JTableHeader header = table.getTableHeader();
        header.setOpaque(true);
        header.setBackground(PANEL2);
        header.setForeground(TEXT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 11));
        header.setReorderingAllowed(false);
        // Own header renderer so the header is dark with light text on every look-and-feel.
        header.setDefaultRenderer(new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focused, int row, int column) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, false, false, row, column);
                l.setOpaque(true);
                l.setBackground(PANEL2);
                l.setForeground(TEXT);
                l.setFont(new Font("Segoe UI", Font.BOLD, 11));
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 1, new Color(48, 66, 91)),
                        new EmptyBorder(6, 8, 6, 8)));
                return l;
            }
        });
    }

    private void styleScroll(JScrollPane scroll) {
        scroll.getViewport().setBackground(PANEL);
        scroll.setBorder(new LineBorder(new Color(48, 66, 91)));
    }

    private void styleTabs(JTabbedPane tabs) {
        tabs.setBorder(new EmptyBorder(5, 10, 0, 10));
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Input / Operation Error",
                JOptionPane.WARNING_MESSAGE);
    }

    private class NetworkChart extends JPanel {
        private int open = 0, scanned = 0;
        NetworkChart() {
            setOpaque(false);
            setPreferredSize(new Dimension(260, 175));
        }
        void setCounts(int open, int scanned) {
            this.open = open;
            this.scanned = scanned;
            repaint();
        }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(MUTED);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            g2.drawString("Ports checked: " + scanned, 12, 22);
            g2.drawString("Open TCP ports: " + open, 12, 43);
            int barWidth = Math.max(0, w - 28);
            g2.setColor(PANEL2);
            g2.fillRoundRect(12, 62, barWidth, 18, 8, 8);
            if (scanned > 0 && open > 0) {
                int openWidth = Math.max(5, (int)(barWidth * (open / (double)scanned)));
                g2.setColor(GREEN);
                g2.fillRoundRect(12, 62, openWidth, 18, 8, 8);
            }
            g2.setColor(TEXT);
            g2.drawString("Open-port ratio", 12, 105);
            g2.setColor(ACCENT);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 24));
            String ratio = scanned == 0 ? "—" : String.format("%.1f%%", open * 100.0 / scanned);
            g2.drawString(ratio, 12, 137);
            g2.dispose();
        }
    }
}
