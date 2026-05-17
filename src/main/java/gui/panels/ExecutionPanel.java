package gui.panels;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;

import bus.AppController;
import bus.TestcaseManager;
import model.ExecutionResult;
import model.Testcase;

/**
 * Panel 3: Execution Control
 * Compile all sources, configure generation params, run the full pipeline,
 * display real-time progress and compile logs.
 */
public class ExecutionPanel extends JPanel {

    private static final Color BG_DARK   = new Color(28, 30, 42);
    private static final Color BG_PANEL  = new Color(36, 38, 52);
    private static final Color BG_INPUT  = new Color(45, 48, 65);
    private static final Color ACCENT    = new Color(100, 180, 255);
    private static final Color TEXT_FG   = new Color(220, 225, 235);
    private static final Color TEXT_DIM  = new Color(140, 155, 175);
    private static final Color GREEN     = new Color(80, 200, 120);
    private static final Color RED       = new Color(255, 80, 80);
    private static final Color ORANGE    = new Color(255, 170, 50);

    private final CodeEditorPanel codeEditorPanel;
    private LogPanel logPanel;
    private TestcaseViewerPanel testcaseViewerPanel;

    // Config controls
    private JSpinner spinTestCount;
    private JSpinner spinStartSeed;
    private JCheckBox chkUseChecker;

    // Status indicators
    private JLabel lblGenStatus;
    private JLabel lblAcStatus;
    private JLabel lblWaStatus;
    private JLabel lblTleStatus;
    private JLabel lblChkStatus;

    // Progress
    private JProgressBar progressBar;
    private JLabel lblProgressText;

    // Action buttons
    private JButton btnCompile;
    private JButton btnGenerate;
    private JButton btnCompileAndRun;
    private JButton btnStop;

    // Compile log
    private JTextArea txtCompileLog;

    // State
    private volatile boolean isRunning = false;

    public ExecutionPanel(CodeEditorPanel codeEditorPanel, LogPanel logPanel) {
        this.codeEditorPanel = codeEditorPanel;
        this.logPanel = logPanel;

        setBackground(BG_DARK);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildLeftPanel(), BorderLayout.WEST);
        add(buildCenterPanel(), BorderLayout.CENTER);
    }

    public void setLogPanel(LogPanel lp) { this.logPanel = lp; }
    public void setTestcaseViewerPanel(TestcaseViewerPanel tv) { this.testcaseViewerPanel = tv; }

    // =========================================================================
    //  LEFT PANEL: Config + Status indicators
    // =========================================================================

    private JPanel buildLeftPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_DARK);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setPreferredSize(new Dimension(280, 0));

        panel.add(buildConfigCard());
        panel.add(Box.createVerticalStrut(12));
        panel.add(buildStatusCard());
        panel.add(Box.createVerticalStrut(12));
        panel.add(buildActionCard());
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    private JPanel buildConfigCard() {
        JPanel card = createCard("Generation Config");
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;

        // Test count
        gbc.gridx = 0; gbc.gridy = 0;
        card.add(dimLabel("Number of Tests:"), gbc);
        gbc.gridx = 1;
        spinTestCount = new JSpinner(new SpinnerNumberModel(20, 1, 1000, 1));
        styleSpinner(spinTestCount);
        card.add(spinTestCount, gbc);

        // Start seed
        gbc.gridx = 0; gbc.gridy = 1;
        card.add(dimLabel("Start Seed:"), gbc);
        gbc.gridx = 1;
        spinStartSeed = new JSpinner(new SpinnerNumberModel(1, 0, 99999, 1));
        styleSpinner(spinStartSeed);
        card.add(spinStartSeed, gbc);

        // Use checker
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        chkUseChecker = new JCheckBox("Use custom Checker");
        chkUseChecker.setForeground(TEXT_FG);
        chkUseChecker.setOpaque(false);
        chkUseChecker.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(chkUseChecker, gbc);

        // Time limit display (read from Problem)
        gbc.gridy = 3; gbc.gridwidth = 2;
        JLabel timeLimitNote = new JLabel("<html><i>Time limit is set in Problem tab.</i></html>");
        timeLimitNote.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        timeLimitNote.setForeground(TEXT_DIM);
        card.add(timeLimitNote, gbc);

        return card;
    }

    private JPanel buildStatusCard() {
        JPanel card = createCard("Compilation Status");
        card.setLayout(new GridLayout(5, 2, 8, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
            createTitledBorderLine("Compilation Status"),
            new EmptyBorder(8, 10, 10, 10)));

        lblGenStatus = statusLabel("Generator");
        lblAcStatus  = statusLabel("AC Solution");
        lblWaStatus  = statusLabel("WA Solution");
        lblTleStatus = statusLabel("TLE Solution");
        lblChkStatus = statusLabel("Checker");

        card.add(dimLabel("Generator:"));   card.add(lblGenStatus);
        card.add(dimLabel("AC Solution:")); card.add(lblAcStatus);
        card.add(dimLabel("WA Solution:")); card.add(lblWaStatus);
        card.add(dimLabel("TLE Solution:")); card.add(lblTleStatus);
        card.add(dimLabel("Checker:"));     card.add(lblChkStatus);

        return card;
    }

    private JPanel buildActionCard() {
        JPanel card = createCard("Actions");
        card.setLayout(new GridLayout(4, 1, 0, 8));
        card.setBorder(BorderFactory.createCompoundBorder(
            createTitledBorderLine("Actions"),
            new EmptyBorder(8, 10, 10, 10)));

        btnCompile       = actionButton("Compile All",        new Color(50, 100, 180));
        btnGenerate      = actionButton("Generate Testcases", new Color(50, 160, 80));
        btnCompileAndRun = actionButton("Compile & Run All",  new Color(140, 60, 200));
        btnStop          = actionButton("Stop",                new Color(180, 50, 50));
        btnStop.setEnabled(false);

        btnCompile.addActionListener(e -> compileAll());
        btnGenerate.addActionListener(e -> generateTestcases());
        btnCompileAndRun.addActionListener(e -> compileAndRun());
        btnStop.addActionListener(e -> stopExecution());

        card.add(btnCompile);
        card.add(btnGenerate);
        card.add(btnCompileAndRun);
        card.add(btnStop);

        return card;
    }

    // =========================================================================
    //  CENTER PANEL: Progress + Compile Log
    // =========================================================================

    private JPanel buildCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG_DARK);

        // Progress section
        JPanel progressSection = new JPanel(new BorderLayout(0, 6));
        progressSection.setBackground(BG_DARK);
        progressSection.setBorder(createTitledBorderLine("Progress"));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setFont(new Font("Segoe UI", Font.BOLD, 12));
        progressBar.setBackground(BG_INPUT);
        progressBar.setForeground(ACCENT);
        progressBar.setPreferredSize(new Dimension(0, 28));

        lblProgressText = new JLabel("Ready to compile and generate.");
        lblProgressText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblProgressText.setForeground(TEXT_DIM);

        progressSection.add(progressBar, BorderLayout.NORTH);
        progressSection.add(lblProgressText, BorderLayout.CENTER);

        // Compile log section
        JPanel logSection = new JPanel(new BorderLayout(0, 4));
        logSection.setBackground(BG_DARK);
        logSection.setBorder(createTitledBorderLine("Compilation Log"));

        txtCompileLog = new JTextArea();
        txtCompileLog.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtCompileLog.setBackground(new Color(16, 18, 28));
        txtCompileLog.setForeground(new Color(180, 220, 180));
        txtCompileLog.setEditable(false);
        txtCompileLog.setLineWrap(true);

        JScrollPane logScroll = new JScrollPane(txtCompileLog);
        logScroll.setBorder(BorderFactory.createLineBorder(new Color(50, 60, 80)));
        logScroll.getVerticalScrollBar().setUnitIncrement(12);

        JButton btnClearLog = new JButton("Clear Log");
        btnClearLog.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        btnClearLog.addActionListener(e -> txtCompileLog.setText(""));
        styleSmallButton(btnClearLog, new Color(70, 75, 100));

        JPanel logHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        logHeader.setOpaque(false);
        logHeader.add(btnClearLog);

        logSection.add(logHeader, BorderLayout.NORTH);
        logSection.add(logScroll, BorderLayout.CENTER);

        panel.add(progressSection, BorderLayout.NORTH);
        panel.add(logSection, BorderLayout.CENTER);

        return panel;
    }

    // =========================================================================
    //  ACTIONS
    // =========================================================================

    private void compileAll() {
        setRunning(true);
        log("=== Compiling all sources ===");
        updateAllStatusLabels("Compiling...", ORANGE);

        SwingWorker<TestcaseManager.CompileReport, Void> worker = new SwingWorker<>() {
            @Override
            protected TestcaseManager.CompileReport doInBackground() {
                codeEditorPanel.syncToController();
                return AppController.getInstance().compileAll();
            }

            @Override
            protected void done() {
                try {
                    TestcaseManager.CompileReport report = get();
                    updateStatusFromReport(report);
                    String summary = report.getSummary();
                    log(summary);
                    txtCompileLog.append(summary + "\n");
                    if (report.allRequiredSucceeded(chkUseChecker.isSelected())) {
                        updateProgress(100, "OK - All required sources compiled!");
                        lblProgressText.setForeground(GREEN);
                    } else {
                        updateProgress(0, "FAIL - Compilation failed, check log above.");
                        lblProgressText.setForeground(RED);
                    }
                } catch (Exception e) {
                    log("ERROR: " + e.getMessage());
                } finally {
                    setRunning(false);
                }
            }
        };
        worker.execute();
    }

    private void generateTestcases() {
        setRunning(true);
        int count = (Integer) spinTestCount.getValue();
        int seed  = (Integer) spinStartSeed.getValue();
        log("=== Generating " + count + " testcases (seed=" + seed + ") ===");
        updateProgress(0, "Starting generation...");

        AppController.getInstance().generateAndValidate(count, seed, new TestcaseManager.ProgressListener() {
            @Override
            public void onProgress(int current, int total, String message) {
                SwingUtilities.invokeLater(() -> {
                    int pct = total > 0 ? (current * 100 / total) : 0;
                    updateProgress(pct, message);
                    log(message);
                });
            }

            @Override
            public void onTestcaseResult(Testcase tc) {
                SwingUtilities.invokeLater(() -> {
                    if (testcaseViewerPanel != null) {
                        testcaseViewerPanel.addOrUpdateTestcase(tc);
                    }
                    log(String.format("  Test %02d: %s — AC:%dms  [%s]",
                        tc.getIndex() + 1, tc.getStatus().getDisplayName(),
                        tc.getAcTimeMs(), tc.getValidationMessage()));
                });
            }

            @Override
            public void onError(String message) {
                SwingUtilities.invokeLater(() -> log("ERROR: " + message));
            }

            @Override
            public void onComplete(List<Testcase> results) {
                SwingUtilities.invokeLater(() -> {
                    long valid = results.stream()
                        .filter(t -> t.getStatus() == Testcase.ValidationStatus.VALID).count();
                    String msg = String.format("Done! %d/%d testcases valid.", valid, results.size());
                    updateProgress(100, msg);
                    log("\n" + msg);
                    lblProgressText.setForeground(valid == results.size() ? GREEN : ORANGE);
                    setRunning(false);
                    if (testcaseViewerPanel != null) testcaseViewerPanel.refresh();
                });
            }
        });
    }

    private void compileAndRun() {
        setRunning(true);
        txtCompileLog.setText("");
        log("=== Compile & Run All ===");
        updateProgress(0, "Compiling all sources...");
        updateAllStatusLabels("Compiling...", ORANGE);

        SwingWorker<TestcaseManager.CompileReport, Void> worker = new SwingWorker<>() {
            @Override
            protected TestcaseManager.CompileReport doInBackground() {
                codeEditorPanel.syncToController();
                return AppController.getInstance().compileAll();
            }

            @Override
            protected void done() {
                try {
                    TestcaseManager.CompileReport report = get();
                    updateStatusFromReport(report);
                    String summary = report.getSummary();
                    log(summary);
                    SwingUtilities.invokeLater(() -> {
                        txtCompileLog.append(summary + "\n");
                        txtCompileLog.setCaretPosition(txtCompileLog.getDocument().getLength());
                    });

                    if (report.allRequiredSucceeded(chkUseChecker.isSelected())) {
                        log("Compilation OK -- starting testcase generation...");
                        updateProgress(5, "Compilation OK — generating testcases...");
                        generateTestcases();
                    } else {
                        log("FAIL - Compilation failed. Fix errors before running.");
                        updateProgress(0, "FAIL - Compilation failed, check Compilation Log.");
                        lblProgressText.setForeground(RED);
                        setRunning(false);
                    }
                } catch (Exception e) {
                    log("ERROR: " + e.getMessage());
                    setRunning(false);
                }
            }
        };
        worker.execute();
    }

    private void stopExecution() {
        // Signal stop (best effort — ProcessBuilder processes will timeout naturally)
        log("Stop requested by user.");
        setRunning(false);
    }

    // =========================================================================
    //  UI HELPERS
    // =========================================================================

    private void setRunning(boolean running) {
        isRunning = running;
        SwingUtilities.invokeLater(() -> {
            btnCompile.setEnabled(!running);
            btnGenerate.setEnabled(!running);
            btnCompileAndRun.setEnabled(!running);
            btnStop.setEnabled(running);
            progressBar.setIndeterminate(running && progressBar.getValue() == 0);
        });
    }

    private void updateProgress(int pct, String message) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setValue(pct);
            progressBar.setString(pct + "%");
            progressBar.setIndeterminate(false);
            lblProgressText.setText(message);
            lblProgressText.setForeground(TEXT_FG);
        });
    }

    private void log(String message) {
        if (logPanel != null) {
            logPanel.append(message);
        }
        System.out.println("[Exec] " + message);
    }

    private void updateStatusFromReport(TestcaseManager.CompileReport r) {
        SwingUtilities.invokeLater(() -> {
            setStatusLabel(lblGenStatus, r.generatorResult);
            setStatusLabel(lblAcStatus,  r.acResult);
            setStatusLabel(lblWaStatus,  r.waResult);
            setStatusLabel(lblTleStatus, r.tleResult);
            setStatusLabel(lblChkStatus, r.checkerResult);
        });
    }

    private void setStatusLabel(JLabel lbl, ExecutionResult r) {
        if (r == null) {
            lbl.setText("—");
            lbl.setForeground(TEXT_DIM);
        } else if (r.isSuccess()) {
            lbl.setText("OK");
            lbl.setForeground(GREEN);
        } else {
            lbl.setText("FAIL");
            lbl.setForeground(RED);
        }
    }

    private void updateAllStatusLabels(String text, Color color) {
        SwingUtilities.invokeLater(() -> {
            for (JLabel lbl : new JLabel[]{lblGenStatus, lblAcStatus, lblWaStatus, lblTleStatus, lblChkStatus}) {
                lbl.setText(text);
                lbl.setForeground(color);
            }
        });
    }

    private JLabel statusLabel(String name) {
        JLabel lbl = new JLabel("—");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(TEXT_DIM);
        return lbl;
    }

    private JLabel dimLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(TEXT_DIM);
        return lbl;
    }

    private JPanel createCard(String title) {
        JPanel card = new JPanel();
        card.setBackground(BG_PANEL);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        card.setBorder(BorderFactory.createCompoundBorder(
            createTitledBorderLine(title),
            new EmptyBorder(8, 10, 10, 10)));
        return card;
    }

    private TitledBorder createTitledBorderLine(String title) {
        TitledBorder b = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(65, 80, 110), 1), title);
        b.setTitleFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setTitleColor(ACCENT);
        return b;
    }

    private JButton actionButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker(), 1),
            new EmptyBorder(8, 16, 8, 16)));
        return b;
    }

    private void styleSpinner(JSpinner s) {
        s.setBackground(BG_INPUT);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        s.setPreferredSize(new Dimension(90, 26));
    }

    private void styleSmallButton(JButton b, Color bg) {
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker()),
            new EmptyBorder(3, 8, 3, 8)));
    }
}
