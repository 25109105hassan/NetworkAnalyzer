
import javax.swing.*;
import java.awt.*;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class LiveNetworkMonitor extends JFrame {

    private JTextField hostField = new JTextField("8.8.8.8", 12);
    private JLabel sentLabel = new JLabel("0");
    private JLabel receivedLabel = new JLabel("0");
    private JLabel lossLabel = new JLabel("0%");
    private JLabel latencyLabel = new JLabel("-- ms");
    private JLabel statusLabel = new JLabel("STOPPED");

    private JTextArea log = new JTextArea();
    private GraphPanel graph = new GraphPanel();

    private ScheduledExecutorService executor;
    private int sent = 0;
    private int received = 0;
    private long totalLatency = 0;

    public LiveNetworkMonitor() {
        setTitle("NetGuard - Live Network Monitor");
        setSize(1050, 700);
        setMinimumSize(new Dimension(800, 550));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        getContentPane().setBackground(new Color(15, 23, 42));
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setBackground(new Color(30, 41, 59));

        JLabel heading = new JLabel("LIVE NETWORK MONITOR");
        heading.setForeground(Color.WHITE);
        heading.setFont(new Font("Arial", Font.BOLD, 22));

        JButton start = new JButton("START");
        JButton stop = new JButton("STOP");

        top.add(heading);
        top.add(new JLabel("Target:"));
        top.add(hostField);
        top.add(start);
        top.add(stop);

        add(top, BorderLayout.NORTH);

        JPanel metrics = new JPanel(new GridLayout(1, 5, 10, 10));
        metrics.setBackground(new Color(15, 23, 42));

        metrics.add(createCard("STATUS", statusLabel));
        metrics.add(createCard("SENT", sentLabel));
        metrics.add(createCard("REPLIES", receivedLabel));
        metrics.add(createCard("PACKET LOSS", lossLabel));
        metrics.add(createCard("AVG LATENCY", latencyLabel));

        graph.setPreferredSize(new Dimension(700, 350));

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setBackground(new Color(15, 23, 42));
        center.add(metrics, BorderLayout.NORTH);
        center.add(graph, BorderLayout.CENTER);

        add(center, BorderLayout.CENTER);

        log.setEditable(false);
        log.setBackground(new Color(2, 6, 23));
        log.setForeground(Color.GREEN);
        JScrollPane scroll = new JScrollPane(log);
        scroll.setPreferredSize(new Dimension(300, 130));
        add(scroll, BorderLayout.SOUTH);

        start.addActionListener(e -> startMonitoring());
        stop.addActionListener(e -> stopMonitoring());
        stop.setEnabled(false);

        start.putClientProperty("monitorStopButton", stop);
    }

    private JPanel createCard(String title, JLabel value) {
        JPanel panel = new JPanel(new GridLayout(2, 1));
        panel.setBackground(new Color(30, 41, 59));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel name = new JLabel(title);
        name.setForeground(Color.LIGHT_GRAY);
        value.setForeground(Color.CYAN);
        value.setFont(new Font("Arial", Font.BOLD, 20));

        panel.add(name);
        panel.add(value);
        return panel;
    }

    private void startMonitoring() {
        if (executor != null && !executor.isShutdown()) return;

        String host = hostField.getText().trim();
        if (host.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Enter a target IP or hostname.");
            return;
        }

        sent = 0;
        received = 0;
        totalLatency = 0;
        log.setText("");
        graph.clear();

        statusLabel.setText("RUNNING");
        hostField.setEnabled(false);

        JButton stop = (JButton) ((JPanel)getContentPane()
                .getComponent(0)).getComponent(4);
        stop.setEnabled(true);
        ((JPanel)getContentPane().getComponent(0))
                .getComponent(3).setEnabled(false);

        log.append("Monitoring started: " + host + "\n");

        executor = Executors.newSingleThreadScheduledExecutor();
        executor.scheduleAtFixedRate(() -> ping(host), 0, 2,
                TimeUnit.SECONDS);
    }

    private void ping(String host) {
        long start = System.nanoTime();
        boolean success = false;
        int ms = -1;

        try {
            success = InetAddress.getByName(host).isReachable(1500);
            if (success) {
                ms = (int) Math.max(1,
                        (System.nanoTime() - start) / 1_000_000);
            }
        } catch (Exception ignored) {
        }

        final boolean reply = success;
        final int latency = ms;

        SwingUtilities.invokeLater(() -> {
            sent++;

            if (reply) {
                received++;
                totalLatency += latency;
                graph.addValue(latency);
                log.append("Reply: " + host + " - " + latency + " ms\n");
            } else {
                graph.addValue(-1);
                log.append("Timeout: " + host + "\n");
            }

            sentLabel.setText(String.valueOf(sent));
            receivedLabel.setText(String.valueOf(received));

            int loss = (sent - received) * 100 / sent;
            lossLabel.setText(loss + "%");

            if (received > 0) {
                latencyLabel.setText(
                        String.format("%.1f ms",
                                totalLatency / (double) received));
            }

            log.setCaretPosition(log.getDocument().getLength());
        });
    }

    private void stopMonitoring() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        statusLabel.setText("STOPPED");
        hostField.setEnabled(true);

        JPanel top = (JPanel)getContentPane().getComponent(0);
        top.getComponent(3).setEnabled(true);
        top.getComponent(4).setEnabled(false);
    }

    private class GraphPanel extends JPanel {
        private final List<Integer> values = new ArrayList<>();

        GraphPanel() {
            setBackground(new Color(15, 23, 42));
            setBorder(BorderFactory.createTitledBorder(
                    BorderFactory.createLineBorder(Color.GRAY),
                    "LIVE LATENCY GRAPH"));
        }

        void addValue(int value) {
            values.add(value);
            if (values.size() > 40) values.remove(0);
            repaint();
        }

        void clear() {
            values.clear();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int left = 50, top = 30;
            int width = getWidth() - 80;
            int height = getHeight() - 75;

            g2.setColor(Color.GRAY);

            for (int i = 0; i <= 4; i++) {
                int y = top + height - i * height / 4;
                g2.drawLine(left, y, left + width, y);
                g2.drawString(String.valueOf(i * 50) + " ms", 5, y + 5);
            }

            int max = 200;
            for (int value : values) {
                if (value > max) max = value + 20;
            }

            int oldX = -1, oldY = -1;

            for (int i = 0; i < values.size(); i++) {
                int value = values.get(i);
                int x = left + i * width / 39;

                if (value < 0) {
                    oldX = -1;
                    oldY = -1;
                    continue;
                }

                int y = top + height -
                        (int)(value * height / (double)max);

                g2.setColor(Color.CYAN);

                if (oldX >= 0) {
                    g2.setStroke(new BasicStroke(2));
                    g2.drawLine(oldX, oldY, x, y);
                }

                g2.fillOval(x - 4, y - 4, 8, 8);
                oldX = x;
                oldY = y;
            }

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new LiveNetworkMonitor().setVisible(true);
        });
    }
}
