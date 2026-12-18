import javax.swing.*;
import javax.swing.plaf.ColorUIResource;
import java.awt.*;

public class NetworkAnalyzer extends JFrame {
    public NetworkAnalyzer() {
        setTitle("NetGuard | Network Analyzer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1180, 760);
        setLocationRelativeTo(null);
        setContentPane(new Dashboard());
    }

    /*
     * The Windows system look-and-feel ignores most custom colors
     * (tab strip, table header, progress bar, scroll bars, disabled text),
     * which made parts of the dark theme look washed out or unreadable.
     * The cross-platform (Metal) look-and-feel respects these colors,
     * so we use it and set the dark-theme defaults here.
     */
    private static void applyDarkTheme() {
        Color bg       = new Color(14, 20, 32);
        Color panel    = new Color(25, 35, 52);
        Color panel2   = new Color(31, 44, 64);
        Color border   = new Color(48, 66, 91);
        Color text     = new Color(230, 238, 248);
        Color muted    = new Color(155, 171, 192);
        Color accent   = new Color(41, 178, 210);
        Color darkText = new Color(14, 20, 32);

        UIManager.put("swing.boldMetal", Boolean.FALSE);

        // Tabs
        // Tabs are light with dark text
        Color tabLight    = new Color(222, 228, 236);
        Color tabSelected = new Color(255, 255, 255);
        UIManager.put("TabbedPane.background", new ColorUIResource(tabLight));
        UIManager.put("TabbedPane.foreground", new ColorUIResource(darkText));
        UIManager.put("TabbedPane.selected", new ColorUIResource(tabSelected));
        UIManager.put("TabbedPane.selectedForeground", new ColorUIResource(darkText));
        UIManager.put("TabbedPane.unselectedBackground", new ColorUIResource(tabLight));
        UIManager.put("TabbedPane.tabAreaBackground", new ColorUIResource(bg));
        UIManager.put("TabbedPane.contentAreaColor", new ColorUIResource(bg));
        UIManager.put("TabbedPane.selectHighlight", new ColorUIResource(accent));
        UIManager.put("TabbedPane.highlight", new ColorUIResource(border));
        UIManager.put("TabbedPane.light", new ColorUIResource(border));
        UIManager.put("TabbedPane.shadow", new ColorUIResource(border));
        UIManager.put("TabbedPane.darkShadow", new ColorUIResource(border));
        UIManager.put("TabbedPane.borderHightlightColor", new ColorUIResource(accent));
        UIManager.put("TabbedPane.focus", new ColorUIResource(accent));
        UIManager.put("TabbedPane.contentBorderInsets", new Insets(1, 0, 0, 0));

        // Progress bar (text color over filled / empty part)
        UIManager.put("ProgressBar.foreground", new ColorUIResource(accent));
        UIManager.put("ProgressBar.background", new ColorUIResource(panel2));
        UIManager.put("ProgressBar.selectionForeground", new ColorUIResource(darkText));
        UIManager.put("ProgressBar.selectionBackground", new ColorUIResource(text));
        UIManager.put("ProgressBar.border", BorderFactory.createLineBorder(border));

        // Buttons: readable text when disabled (e.g. START SCAN during a scan)
        UIManager.put("Button.disabledText", new ColorUIResource(muted));
        UIManager.put("Button.select", new ColorUIResource(new Color(8, 14, 24)));

        // Table header
        UIManager.put("TableHeader.background", new ColorUIResource(panel2));
        UIManager.put("TableHeader.foreground", new ColorUIResource(text));
        UIManager.put("TableHeader.cellBorder", BorderFactory.createMatteBorder(0, 0, 1, 1, border));

        // Scroll bars
        UIManager.put("ScrollBar.background", new ColorUIResource(panel));
        UIManager.put("ScrollBar.track", new ColorUIResource(panel));
        UIManager.put("ScrollBar.thumb", new ColorUIResource(border));
        UIManager.put("ScrollBar.thumbShadow", new ColorUIResource(border));
        UIManager.put("ScrollBar.thumbHighlight", new ColorUIResource(new Color(65, 83, 108)));
        UIManager.put("ScrollBar.thumbDarkShadow", new ColorUIResource(panel));
        UIManager.put("ScrollBar.shadow", new ColorUIResource(panel));
        UIManager.put("ScrollBar.highlight", new ColorUIResource(panel));
        UIManager.put("ScrollBar.darkShadow", new ColorUIResource(panel));

        // Text selection
        UIManager.put("TextField.selectionBackground", new ColorUIResource(new Color(39, 92, 116)));
        UIManager.put("TextField.selectionForeground", new ColorUIResource(Color.WHITE));
        UIManager.put("TextArea.selectionBackground", new ColorUIResource(new Color(39, 92, 116)));
        UIManager.put("TextArea.selectionForeground", new ColorUIResource(Color.WHITE));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) { }
            applyDarkTheme();
            new NetworkAnalyzer().setVisible(true);
        });
    }
}
