package gui;

import bus.AppController;
import gui.panels.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * Main Application Frame
 * Hosts all panels in a tabbed layout
 */
public class MainFrame extends JFrame {

    private JTabbedPane tabbedPane;

    // Panels (tabs)
    private ProblemPanel problemPanel;
    private CodeEditorPanel codeEditorPanel;
    private ExecutionPanel executionPanel;
    private TestcaseViewerPanel testcaseViewerPanel;
    private LogPanel logPanel;

    public MainFrame() {
        super("Contest Testing System — IOI/ICPC Testcase Tool");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 720));
        setPreferredSize(new Dimension(1300, 820));

        initComponents();
        setupLayout();
        setupMenuBar();
        setupWindowListener();

        pack();
        setLocationRelativeTo(null);
    }

    private void initComponents() {
        // QUAN TRỌNG: logPanel phải khởi tạo TRƯỚC executionPanel để tránh NullPointerException
        logPanel            = new LogPanel();
        problemPanel        = new ProblemPanel();
        codeEditorPanel     = new CodeEditorPanel();
        testcaseViewerPanel = new TestcaseViewerPanel();

        // executionPanel nhận logPanel đã sẵn sàng
        executionPanel = new ExecutionPanel(codeEditorPanel, logPanel);
        executionPanel.setLogPanel(logPanel);
        executionPanel.setTestcaseViewerPanel(testcaseViewerPanel);
    }

    private void setupLayout() {
        // Header bar
        JPanel header = createHeader();

        // Tab pane
        tabbedPane = new JTabbedPane(JTabbedPane.TOP);
        String emojiFont = "Segoe UI Emoji";
        if (System.getProperty("os.name").toLowerCase().contains("mac")) {
            emojiFont = "Apple Color Emoji";
        } else if (System.getProperty("os.name").toLowerCase().contains("linux")) {
            emojiFont = "Noto Color Emoji";
        }
        Font tabFont = new Font(emojiFont, Font.PLAIN, 13);
        if (!tabFont.getFamily().equals(emojiFont)) {
            tabFont = new Font("Dialog", Font.BOLD, 13);
        }
        tabbedPane.setFont(tabFont);
        tabbedPane.setBackground(new Color(28, 30, 45));
        tabbedPane.setForeground(new Color(200, 215, 235));

        UIManager.put("TabbedPane.tabInsets", new Insets(8, 16, 8, 16));
        UIManager.put("TabbedPane.selectedBackground", new Color(45, 50, 72));
        UIManager.put("TabbedPane.hoverBackground",    new Color(38, 42, 60));

        tabbedPane.addTab("Problem",     problemPanel);
        tabbedPane.addTab("Code Editor", codeEditorPanel);
        tabbedPane.addTab("Run & Test",  executionPanel);
        tabbedPane.addTab("Testcases",   testcaseViewerPanel);
        tabbedPane.addTab("Log",         logPanel);

        JPanel statusBar = createStatusBar();

        setLayout(new BorderLayout(0, 0));
        add(header, BorderLayout.NORTH);
        add(tabbedPane, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                GradientPaint gp = new GradientPaint(0, 0, new Color(20, 22, 38), getWidth(), 0, new Color(30, 35, 58));
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(60, 80, 130));
                g2.drawLine(0, getHeight()-1, getWidth(), getHeight()-1);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel title = new JLabel("Contest Testing System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(new Color(110, 195, 255));

        JLabel subtitle = new JLabel("IOI / ICPC Testcase Preparation & Validation Tool  |  v1.1.0");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(new Color(140, 165, 195));

        JPanel titleGroup = new JPanel();
        titleGroup.setOpaque(false);
        titleGroup.setLayout(new BoxLayout(titleGroup, BoxLayout.Y_AXIS));
        titleGroup.add(title);
        titleGroup.add(Box.createVerticalStrut(2));
        titleGroup.add(subtitle);

        JPanel leftGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftGroup.setOpaque(false);
        leftGroup.add(titleGroup);

        JButton btnExport = createHeaderButton("Export Test",    new Color(50, 120, 75));
        btnExport.addActionListener(e -> exportTestcases());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btnPanel.setOpaque(false);
        btnPanel.add(btnExport);

        header.add(leftGroup, BorderLayout.WEST);
        header.add(btnPanel, BorderLayout.EAST);
        return header;
    }

    private JButton createHeaderButton(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker(), 1),
            new EmptyBorder(6, 14, 6, 14)));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(bg.brighter()); }
            @Override public void mouseExited (MouseEvent e) { btn.setBackground(bg); }
        });
        return btn;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(18, 20, 32));
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(50, 65, 95)),
            new EmptyBorder(5, 14, 5, 14)));

        JLabel status = new JLabel("Sẵn sàng — Dự án: " +
            AppController.getInstance().getProjectRoot());
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        status.setForeground(new Color(130, 150, 170));

        JLabel version = new JLabel("v1.1.0  |  Contest Testing System");
        version.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        version.setForeground(new Color(90, 110, 140));

        bar.add(status, BorderLayout.WEST);
        bar.add(version, BorderLayout.EAST);
        return bar;
    }

    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        menuBar.setBackground(new Color(35, 35, 50));

        JMenu fileMenu = new JMenu("File");
        fileMenu.setForeground(Color.WHITE);
        JMenuItem exportItem = new JMenuItem("Export Testcases...");
        JMenuItem exitItem   = new JMenuItem("Exit");

        exportItem.addActionListener(e -> exportTestcases());
        exitItem.addActionListener(e -> exitApplication());

        fileMenu.add(exportItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        helpMenu.setForeground(Color.WHITE);
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> showAbout());
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(helpMenu);
        setJMenuBar(menuBar);
    }

    private void setupWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });
    }

    private void exportTestcases() {
        JFileChooser fc = new JFileChooser();
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Select Export Directory");
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String targetDir = fc.getSelectedFile().getAbsolutePath();
                int count = AppController.getInstance().exportTestcases(targetDir);
                JOptionPane.showMessageDialog(this,
                    "Exported " + count + " files to:\n" + targetDir,
                    "Export Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAbout() {
        JOptionPane.showMessageDialog(this,
            "<html><b>Contest Testing System v1.1.0</b><br>" +
            "IOI/ICPC Testcase Preparation & Validation Tool<br><br>" +
            "Features:<br>" +
            "• OCR problem extraction (Tesseract)<br>" +
            "• C++/Java/Python compilation & execution<br>" +
            "• AI-powered code generation (Groq Llama)<br>" +
            "• Auto testcase generation & validation<br>" +
            "• AC/WA/TLE validation pipeline<br><br>" +
            "Built with Java Swing + ProcessBuilder</html>",
            "About", JOptionPane.INFORMATION_MESSAGE);
    }

    private void exitApplication() {
        int opt = JOptionPane.showConfirmDialog(this,
            "Thoát ứng dụng?", "Exit",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (opt == JOptionPane.NO_OPTION) {
            return;
        }
        AppController.getInstance().shutdown();
        System.exit(0);
    }
}
