package gui.panels;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Panel 5: Log Output Panel
 * Displays timestamped execution logs with color-coded severity
 */
public class LogPanel extends JPanel {

    private static final Color BG_DARK  = new Color(16, 18, 28);
    private static final Color ACCENT   = new Color(100, 180, 255);
    private static final Color GREEN    = new Color(80, 200, 120);
    private static final Color RED      = new Color(255, 100, 100);
    private static final Color ORANGE   = new Color(255, 180, 50);
    private static final Color TEXT_DIM = new Color(140, 155, 175);
    private static final Color TEXT_FG  = new Color(200, 210, 220);

    private JTextPane logPane;
    private StyledDocument doc;
    private JLabel lblLineCount;

    private static final DateTimeFormatter TIME_FMT =
        DateTimeFormatter.ofPattern("HH:mm:ss");

    public LogPanel() {
        setBackground(BG_DARK);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        buildUI();
    }

    private void buildUI() {
        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(28, 30, 44));
        header.setBorder(new EmptyBorder(6, 10, 6, 10));

        JLabel title = new JLabel("Execution Log");
        title.setFont(new Font("Segoe UI", Font.BOLD, 14));
        title.setForeground(ACCENT);

        lblLineCount = new JLabel("0 lines");
        lblLineCount.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblLineCount.setForeground(TEXT_DIM);

        JButton btnClear = new JButton("Clear");
        btnClear.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnClear.setBackground(new Color(70, 55, 55));
        btnClear.setForeground(Color.WHITE);
        btnClear.setFocusPainted(false);
        btnClear.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnClear.addActionListener(e -> clearLog());

        JButton btnCopy = new JButton("Copy All");
        btnCopy.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnCopy.setBackground(new Color(50, 70, 100));
        btnCopy.setForeground(Color.WHITE);
        btnCopy.setFocusPainted(false);
        btnCopy.setBorder(new EmptyBorder(4, 10, 4, 10));
        btnCopy.addActionListener(e -> copyAll());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnRow.setOpaque(false);
        btnRow.add(lblLineCount);
        btnRow.add(btnCopy);
        btnRow.add(btnClear);

        header.add(title, BorderLayout.WEST);
        header.add(btnRow, BorderLayout.EAST);

        // Log pane
        logPane = new JTextPane();
        logPane.setBackground(BG_DARK);
        logPane.setForeground(TEXT_FG);
        logPane.setFont(new Font("Consolas", Font.PLAIN, 12));
        logPane.setEditable(false);
        doc = logPane.getStyledDocument();

        JScrollPane scroll = new JScrollPane(logPane);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(45, 55, 80)));
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);

        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        // Initial message
        append("=== Contest Testing System Log ===");
        append("Ready. Compile sources and generate testcases from the 'Run & Test' tab.");
    }

    /**
     * Append a plain log message (auto-detects severity by prefix)
     */
    public void append(String message) {
        if (message == null) return;
        SwingUtilities.invokeLater(() -> {
            try {
                String timestamp = "[" + LocalTime.now().format(TIME_FMT) + "] ";

                // Timestamp style
                Style tsStyle = logPane.addStyle("ts", null);
                StyleConstants.setForeground(tsStyle, new Color(90, 110, 140));
                StyleConstants.setFontFamily(tsStyle, "Consolas");
                StyleConstants.setFontSize(tsStyle, 11);

                // Message style based on content
                Style msgStyle = logPane.addStyle("msg", null);
                StyleConstants.setFontFamily(msgStyle, "Consolas");
                StyleConstants.setFontSize(msgStyle, 12);
                Color msgColor = detectColor(message);
                StyleConstants.setForeground(msgStyle, msgColor);

                doc.insertString(doc.getLength(), timestamp, tsStyle);
                doc.insertString(doc.getLength(), message + "\n", msgStyle);

                // Auto-scroll to bottom
                logPane.setCaretPosition(doc.getLength());

                // Update line count
                int lines = doc.getDefaultRootElement().getElementCount();
                lblLineCount.setText(lines + " lines");

            } catch (BadLocationException e) {
                // Ignore
            }
        });
    }

    private Color detectColor(String msg) {
        if (msg == null) return TEXT_FG;
        String lower = msg.toLowerCase();
        if (lower.contains("error") || lower.contains("failed") || lower.contains("fail") || lower.contains("[fail]"))
            return RED;
        if (lower.contains("warning") || lower.contains("tle") || lower.contains("⚠"))
            return ORANGE;
        if (lower.contains("ok") || lower.contains("success") || lower.contains("[ok]") || lower.contains("valid"))
            return GREEN;
        if (lower.contains("===") || lower.contains("compil") || lower.contains("generat"))
            return ACCENT;
        return TEXT_FG;
    }

    private void clearLog() {
        try {
            doc.remove(0, doc.getLength());
            lblLineCount.setText("0 lines");
        } catch (BadLocationException e) {
            // ignore
        }
    }

    private void copyAll() {
        String text = logPane.getText();
        java.awt.datatransfer.StringSelection sel = new java.awt.datatransfer.StringSelection(text);
        java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(sel, sel);
    }
}
