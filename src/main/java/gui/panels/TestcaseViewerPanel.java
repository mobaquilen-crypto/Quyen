package gui.panels;

import bus.AppController;
import model.Testcase;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel 4: Testcase Viewer
 * Shows a table of all generated testcases with their status, timing, and content preview.
 */
public class TestcaseViewerPanel extends JPanel {

    private static final Color BG_DARK   = new Color(28, 30, 42);
    private static final Color BG_TABLE  = new Color(32, 34, 48);
    private static final Color BG_SELECT = new Color(55, 75, 120);
    private static final Color ACCENT    = new Color(100, 180, 255);
    private static final Color TEXT_FG   = new Color(220, 225, 235);
    private static final Color TEXT_DIM  = new Color(140, 155, 175);
    private static final Color GREEN     = new Color(80, 200, 120);
    private static final Color RED       = new Color(255, 80, 80);
    private static final Color ORANGE    = new Color(255, 170, 50);

    private static final String[] COLUMNS = {
        "#", "Status", "AC Time (ms)", "TLE Time (ms)", "WA Match?", "Validation Notes"
    };

    private DefaultTableModel tableModel;
    private JTable table;
    private List<Testcase> testcaseData = new ArrayList<>();

    // Detail panels
    private JTextArea txtInput;
    private JTextArea txtExpectedOutput;
    private JTextArea txtAcOutput;
    private JTextArea txtWaOutput;

    // Summary labels
    private JLabel lblTotal;
    private JLabel lblValid;
    private JLabel lblInvalid;

    public TestcaseViewerPanel() {
        setBackground(BG_DARK);
        setLayout(new BorderLayout(8, 8));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(buildTopBar(), BorderLayout.NORTH);
        add(buildMainSplit(), BorderLayout.CENTER);
        add(buildSummaryBar(), BorderLayout.SOUTH);
    }

    // =========================================================================
    //  TOP BAR
    // =========================================================================

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        bar.setBackground(BG_DARK);

        JButton btnRefresh = actionButton("Refresh", new Color(50, 90, 160));
        JButton btnClear   = actionButton("Clear All", new Color(160, 50, 50));
        JButton btnExport  = actionButton("Export...", new Color(60, 130, 60));

        btnRefresh.addActionListener(e -> refresh());
        btnClear.addActionListener(e -> clearAll());
        btnExport.addActionListener(e -> export());

        JLabel lbl = new JLabel("Generated Testcases");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lbl.setForeground(ACCENT);

        bar.add(lbl);
        bar.add(Box.createHorizontalStrut(20));
        bar.add(btnRefresh);
        bar.add(btnClear);
        bar.add(btnExport);
        return bar;
    }

    // =========================================================================
    //  MAIN SPLIT: TABLE (left) | DETAIL (right)
    // =========================================================================

    private JSplitPane buildMainSplit() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            buildTablePanel(), buildDetailPanel());
        split.setResizeWeight(0.45);
        split.setDividerSize(5);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        return split;
    }

    private JPanel buildTablePanel() {
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        table = new JTable(tableModel);
        table.setFont(new Font("Consolas", Font.PLAIN, 12));
        table.setBackground(BG_TABLE);
        table.setForeground(TEXT_FG);
        table.setGridColor(new Color(45, 50, 70));
        table.setRowHeight(26);
        table.setSelectionBackground(BG_SELECT);
        table.setSelectionForeground(Color.WHITE);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);

        // Column widths
        int[] widths = {40, 80, 95, 105, 75, 999};
        int[] minWidths = {40, 80, 95, 105, 75, 300};
        for (int i = 0; i < widths.length; i++) {
            TableColumn col = table.getColumnModel().getColumn(i);
            col.setPreferredWidth(widths[i]);
            col.setMinWidth(minWidths[i]);
        }
        // Allow Validation Notes column to expand freely
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);

        // Custom cell renderer for status column
        table.getColumnModel().getColumn(1).setCellRenderer(new StatusCellRenderer());

        // Tooltip + no-truncate renderer for Validation Notes column
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean isSelected, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, col);
                String text = value != null ? value.toString() : "";
                setText(text);
                setToolTipText("<html><body style='width:480px;font-family:Consolas;font-size:11px;'>"
                    + text.replace("\n", "<br>") + "</body></html>");
                setFont(new Font("Consolas", Font.PLAIN, 11));
                setForeground(isSelected ? Color.WHITE : new Color(200, 215, 235));
                setBackground(isSelected ? new Color(55, 75, 120) : new Color(32, 34, 48));
                setBorder(new EmptyBorder(2, 6, 2, 6));
                return this;
            }
        });

        // Header style
        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(40, 45, 65));
        header.setForeground(ACCENT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setReorderingAllowed(false);

        // Selection listener → update detail panel
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = table.getSelectedRow();
                if (row >= 0 && row < testcaseData.size()) {
                    showDetail(testcaseData.get(row));
                }
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(55, 65, 90)));
        scroll.setBackground(BG_TABLE);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);
        panel.setBorder(createTitled("Testcase List"));
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDetailPanel() {
        JPanel panel = new JPanel(new GridLayout(2, 2, 6, 6));
        panel.setBackground(BG_DARK);
        panel.setBorder(createTitled("Testcase Detail"));

        txtInput          = makeTextArea();
        txtExpectedOutput = makeTextArea();
        txtAcOutput       = makeTextArea();
        txtWaOutput       = makeTextArea();

        panel.add(wrapScroll(txtInput, "Input (.inp)"));
        panel.add(wrapScroll(txtExpectedOutput, "Expected Output (.out)"));
        panel.add(wrapScroll(txtAcOutput, "AC Output"));
        panel.add(wrapScroll(txtWaOutput, "WA Output"));

        return panel;
    }

    private JPanel buildSummaryBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 4));
        bar.setBackground(new Color(30, 32, 46));
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(55, 65, 90)));

        lblTotal   = summaryLabel("Total: 0", TEXT_DIM);
        lblValid   = summaryLabel("Valid: 0", GREEN);
        lblInvalid = summaryLabel("Invalid: 0", RED);

        bar.add(lblTotal);
        bar.add(lblValid);
        bar.add(lblInvalid);
        return bar;
    }

    // =========================================================================
    //  DATA OPERATIONS
    // =========================================================================

    public void addOrUpdateTestcase(Testcase tc) {
        SwingUtilities.invokeLater(() -> {
            // Update or add in list
            while (testcaseData.size() <= tc.getIndex()) {
                testcaseData.add(null);
            }
            testcaseData.set(tc.getIndex(), tc);

            // Update or add row in table
            if (tc.getIndex() < tableModel.getRowCount()) {
                updateRow(tc.getIndex(), tc);
            } else {
                while (tableModel.getRowCount() < tc.getIndex()) {
                    tableModel.addRow(new Object[]{"—", "—", "—", "—", "—", "—"});
                }
                tableModel.addRow(buildRow(tc));
            }
            updateSummary();
        });
    }

    public void refresh() {
        // Re-read from AppController's testcase manager
        List<Testcase> tcs = AppController.getInstance().getTestcaseManager().getTestcases();
        tableModel.setRowCount(0);
        testcaseData.clear();
        for (Testcase tc : tcs) {
            testcaseData.add(tc);
            tableModel.addRow(buildRow(tc));
        }
        updateSummary();
    }

    private void clearAll() {
        tableModel.setRowCount(0);
        testcaseData.clear();
        clearDetail();
        updateSummary();
    }

    private void export() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Export Testcases To...");
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                int count = AppController.getInstance().exportTestcases(
                    fc.getSelectedFile().getAbsolutePath());
                JOptionPane.showMessageDialog(this,
                    "Exported " + count + " files successfully.",
                    "Export Done", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Export failed: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showDetail(Testcase tc) {
        if (tc == null) { clearDetail(); return; }
        try {
            String inp = tc.getInputPath() != null
                ? Files.readString(Path.of(tc.getInputPath())) : "(no input)";
            String out = tc.getExpectedOutputPath() != null
                ? Files.readString(Path.of(tc.getExpectedOutputPath())) : "(no output)";
            txtInput.setText(inp);
            txtExpectedOutput.setText(out);
            txtAcOutput.setText(tc.getAcOutput() != null ? tc.getAcOutput() : "");
            txtWaOutput.setText(tc.getWaOutput() != null ? tc.getWaOutput() : "");
        } catch (IOException e) {
            txtInput.setText("Error reading file: " + e.getMessage());
        }
        txtInput.setCaretPosition(0);
        txtExpectedOutput.setCaretPosition(0);
        txtAcOutput.setCaretPosition(0);
        txtWaOutput.setCaretPosition(0);
    }

    private void clearDetail() {
        txtInput.setText("");
        txtExpectedOutput.setText("");
        txtAcOutput.setText("");
        txtWaOutput.setText("");
    }

    private Object[] buildRow(Testcase tc) {
        boolean waMatch = tc.getWaOutput() != null && tc.getAcOutput() != null &&
            normalize(tc.getWaOutput()).equals(normalize(tc.getAcOutput()));
        return new Object[]{
            tc.getIndex() + 1,
            tc.getStatus().getDisplayName(),
            tc.getAcTimeMs(),
            tc.getTleTimeMs() > 0 ? tc.getTleTimeMs() : "—",
            waMatch ? "SAME" : "DIFF",
            tc.getValidationMessage() != null ? tc.getValidationMessage() : ""
        };
    }

    private void updateRow(int row, Testcase tc) {
        Object[] data = buildRow(tc);
        for (int c = 0; c < data.length; c++) {
            tableModel.setValueAt(data[c], row, c);
        }
    }

    private void updateSummary() {
        long total   = testcaseData.stream().filter(t -> t != null).count();
        long valid   = testcaseData.stream().filter(t -> t != null &&
            t.getStatus() == Testcase.ValidationStatus.VALID).count();
        long invalid = testcaseData.stream().filter(t -> t != null &&
            t.getStatus() == Testcase.ValidationStatus.INVALID).count();
        lblTotal.setText("Total: " + total);
        lblValid.setText("Valid: " + valid);
        lblInvalid.setText("Invalid: " + invalid);
    }

    private String normalize(String s) {
        if (s == null) return "";
        return s.trim()
                .replaceAll("\\r\\n", "\n")
                .replaceAll("\\r", "\n")
                .replaceAll("[ \\t]+\\n", "\n")
                .replaceAll("\\n+$", "");
    }

    // =========================================================================
    //  STYLE HELPERS
    // =========================================================================

    private JTextArea makeTextArea() {
        JTextArea ta = new JTextArea();
        ta.setFont(new Font("Consolas", Font.PLAIN, 11));
        ta.setBackground(new Color(20, 22, 34));
        ta.setForeground(new Color(200, 210, 220));
        ta.setEditable(false);
        ta.setLineWrap(true);
        return ta;
    }

    private JScrollPane wrapScroll(JTextArea ta, String title) {
        JScrollPane sp = new JScrollPane(ta);
        sp.setBorder(BorderFactory.createCompoundBorder(
            createTitled(title),
            BorderFactory.createLineBorder(new Color(45, 55, 80))));
        return sp;
    }

    private TitledBorder createTitled(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(65, 80, 110), 1), title);
        b.setTitleFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setTitleColor(ACCENT);
        return b;
    }

    private JButton actionButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker()),
            new EmptyBorder(5, 12, 5, 12)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JLabel summaryLabel(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(color);
        return l;
    }

    // =========================================================================
    //  STATUS RENDERER
    // =========================================================================

    static class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(new Font("Segoe UI", Font.BOLD, 11));
            setHorizontalAlignment(CENTER);
            String text = value != null ? value.toString() : "";
            if (text.contains("Valid"))        setForeground(new Color(80, 200, 120));
            else if (text.contains("Invalid")) setForeground(new Color(255, 80, 80));
            else if (text.contains("Running")) setForeground(new Color(255, 200, 50));
            else if (text.contains("Error"))   setForeground(new Color(255, 130, 50));
            else                               setForeground(new Color(160, 170, 185));
            if (isSelected) setForeground(Color.WHITE);
            return this;
        }
    }
}
