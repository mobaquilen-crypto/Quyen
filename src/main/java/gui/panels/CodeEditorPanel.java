package gui.panels;

import bus.AppController;
import bus.AICodeGenerator;
import model.SourceCode;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

/**
 * Panel 2: Source Code Editor
 * 5 tabs: Generator | Checker | AC Solution | WA Solution | TLE Solution
 * Each tab has a full code editor with syntax-ish highlighting and language selector
 */
public class CodeEditorPanel extends JPanel {

    private static final Color BG_DARK  = new Color(28, 30, 42);
    private static final Color BG_PANEL = new Color(36, 38, 52);
    private static final Color BG_EDITOR = new Color(20, 22, 34);
    private static final Color ACCENT   = new Color(100, 180, 255);
    private static final Color TEXT_FG  = new Color(220, 225, 235);
    private static final Color TEXT_DIM = new Color(140, 155, 175);

    // Map: SourceCode.Type → JTextArea
    private final Map<SourceCode.Type, JTextArea> editors = new HashMap<>();
    private final Map<SourceCode.Type, JComboBox<String>> langSelectors = new HashMap<>();
    private final Map<SourceCode.Type, JLabel> statusLabels = new HashMap<>();

    private JTabbedPane tabPane;

    public CodeEditorPanel() {
        setBackground(BG_DARK);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        buildTabs();
    }

    private void buildTabs() {
        tabPane = new JTabbedPane(JTabbedPane.LEFT);
        tabPane.setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabPane.setBackground(BG_PANEL);
        tabPane.setForeground(TEXT_FG);

        // Tab entries: (Type, tabLabel, icon, defaultCode)
        addEditorTab(SourceCode.Type.GENERATOR,    "Generator",
            getDefaultGeneratorCode());
        addEditorTab(SourceCode.Type.CHECKER,      "Checker",
            getDefaultCheckerCode());
        addEditorTab(SourceCode.Type.AC_SOLUTION,  "AC Solution",
            getDefaultACCode());
        addEditorTab(SourceCode.Type.WA_SOLUTION,  "WA Solution",
            getDefaultWACode());
        addEditorTab(SourceCode.Type.TLE_SOLUTION, "TLE Solution",
            getDefaultTLECode());

        add(tabPane, BorderLayout.CENTER);
    }

    private void addEditorTab(SourceCode.Type type, String title, String defaultCode) {
        // Language selector
        JComboBox<String> langBox = new JComboBox<>(new String[]{"C++", "Java", "Python"});
        langBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        langBox.setBackground(new Color(50, 55, 75));
        langBox.setForeground(TEXT_FG);
        langBox.setPreferredSize(new Dimension(100, 26));

        // Status label (line count, char count)
        JLabel statusLabel = new JLabel("0 lines | 0 chars");
        statusLabel.setFont(new Font("Consolas", Font.PLAIN, 11));
        statusLabel.setForeground(TEXT_DIM);

        // Main editor
        JTextArea editor = new JTextArea(defaultCode);
        editor.setFont(new Font("Consolas", Font.PLAIN, 13));
        editor.setBackground(BG_EDITOR);
        editor.setForeground(new Color(200, 210, 220));
        editor.setCaretColor(new Color(130, 200, 255));
        editor.setSelectionColor(new Color(60, 80, 130));
        editor.setTabSize(4);
        editor.setLineWrap(false);
        editor.setWrapStyleWord(false);

        // Update status on document change
        editor.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { updateStatus(editor, statusLabel); }
            public void removeUpdate(DocumentEvent e)  { updateStatus(editor, statusLabel); }
            public void changedUpdate(DocumentEvent e) { updateStatus(editor, statusLabel); }
        });

        // Line number gutter
        JScrollPane scroll = new JScrollPane(editor);
        scroll.setRowHeaderView(new LineNumberComponent(editor));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(55, 65, 90)));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(BG_EDITOR);

        // Toolbar
        JPanel toolbar = buildEditorToolbar(type, editor, langBox, statusLabel);

        // Tab content panel
        JPanel content = new JPanel(new BorderLayout(0, 4));
        content.setBackground(BG_DARK);
        content.add(toolbar, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);

        tabPane.addTab(title, content);

        editors.put(type, editor);
        langSelectors.put(type, langBox);
        statusLabels.put(type, statusLabel);

        updateStatus(editor, statusLabel);
    }

    private JPanel buildEditorToolbar(SourceCode.Type type, JTextArea editor,
                                       JComboBox<String> langBox, JLabel statusLabel) {
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setBackground(BG_PANEL);
        toolbar.setBorder(new EmptyBorder(6, 8, 6, 8));

        // Left side: type label + language selector
        JLabel typeLabel = new JLabel(type.getDisplayName());
        typeLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        typeLabel.setForeground(ACCENT);

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftPanel.setOpaque(false);
        leftPanel.add(typeLabel);
        leftPanel.add(new JLabel("Language:") {{
            setForeground(TEXT_DIM);
            setFont(new Font("Segoe UI", Font.PLAIN, 12));
        }});
        leftPanel.add(langBox);

        // Right side: action buttons + status
        JButton btnClear    = smallButton("Clear", new Color(140, 50, 50));
        JButton btnLoad     = smallButton("Load File", new Color(60, 80, 140));
        JButton btnTemplate = smallButton("Template", new Color(80, 100, 50));
        JButton btnAI       = smallButton("AI Generate", new Color(100, 60, 160));

        btnClear.addActionListener(e -> {
            if (JOptionPane.showConfirmDialog(this, "Clear this editor?",
                "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                editor.setText("");
            }
        });

        btnLoad.addActionListener(e -> loadFromFile(editor));
        btnTemplate.addActionListener(e -> loadTemplate(type, editor, langBox));
        btnAI.addActionListener(e -> openAIGenerateDialog(type, editor, langBox));

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightPanel.setOpaque(false);
        rightPanel.add(statusLabel);
        rightPanel.add(btnAI);
        rightPanel.add(btnTemplate);
        rightPanel.add(btnLoad);
        rightPanel.add(btnClear);

        toolbar.add(leftPanel, BorderLayout.WEST);
        toolbar.add(rightPanel, BorderLayout.EAST);
        return toolbar;
    }

    private void updateStatus(JTextArea editor, JLabel label) {
        int lines = editor.getLineCount();
        int chars = editor.getText().length();
        label.setText(lines + " lines | " + chars + " chars");
    }

    private void loadFromFile(JTextArea editor) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Source Files (cpp, java, py)", "cpp", "cc", "java", "py"));
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                String content = Files.readString(fc.getSelectedFile().toPath());
                editor.setText(content);
                editor.setCaretPosition(0);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Cannot read file: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadTemplate(SourceCode.Type type, JTextArea editor, JComboBox<String> langBox) {
        String lang = (String) langBox.getSelectedItem();
        String template = getTemplate(type, lang);
        editor.setText(template);
        editor.setCaretPosition(0);
    }

    // =========================================================================
    //  SYNC WITH CONTROLLER
    // =========================================================================

    public void syncToController() {
        AppController ctrl = AppController.getInstance();
        syncSource(ctrl.getGeneratorSource(), SourceCode.Type.GENERATOR);
        syncSource(ctrl.getCheckerSource(),   SourceCode.Type.CHECKER);
        syncSource(ctrl.getAcSource(),         SourceCode.Type.AC_SOLUTION);
        syncSource(ctrl.getWaSource(),         SourceCode.Type.WA_SOLUTION);
        syncSource(ctrl.getTleSource(),         SourceCode.Type.TLE_SOLUTION);
    }

    private void syncSource(SourceCode source, SourceCode.Type type) {
        JTextArea editor = editors.get(type);
        JComboBox<String> langBox = langSelectors.get(type);
        if (editor == null || source == null) return;

        source.setCode(editor.getText());
        String selectedLang = (String) langBox.getSelectedItem();
        if ("Java".equals(selectedLang)) source.setLanguage(SourceCode.Language.JAVA);
        else if ("Python".equals(selectedLang)) source.setLanguage(SourceCode.Language.PYTHON);
        else source.setLanguage(SourceCode.Language.CPP);
    }

    public String getCode(SourceCode.Type type) {
        JTextArea e = editors.get(type);
        return e != null ? e.getText() : "";
    }

    public SourceCode.Language getLanguage(SourceCode.Type type) {
        JComboBox<String> box = langSelectors.get(type);
        if (box == null) return SourceCode.Language.CPP;
        String sel = (String) box.getSelectedItem();
        if ("Java".equals(sel)) return SourceCode.Language.JAVA;
        if ("Python".equals(sel)) return SourceCode.Language.PYTHON;
        return SourceCode.Language.CPP;
    }

    // =========================================================================
    //  STYLE HELPERS
    // =========================================================================

    private JButton smallButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker()),
            new EmptyBorder(3, 10, 3, 10)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // =========================================================================
    //  DEFAULT CODE TEMPLATES
    // =========================================================================

    private String getDefaultGeneratorCode() {
        return "// Generator - receives seed as argv[1]\n" +
               "#include <bits/stdc++.h>\n" +
               "using namespace std;\n\n" +
               "mt19937 rng;\n\n" +
               "int randInt(int lo, int hi) {\n" +
               "    return uniform_int_distribution<int>(lo, hi)(rng);\n" +
               "}\n\n" +
               "int main(int argc, char* argv[]) {\n" +
               "    int seed = argc > 1 ? atoi(argv[1]) : 42;\n" +
               "    rng.seed(seed);\n\n" +
               "    // TODO: Generate test input\n" +
               "    int n = randInt(1, 100000);\n" +
               "    cout << n << \"\\n\";\n" +
               "    for (int i = 0; i < n; i++) {\n" +
               "        cout << randInt(1, 1000000000);\n" +
               "        if (i < n-1) cout << \" \";\n" +
               "    }\n" +
               "    cout << \"\\n\";\n" +
               "    return 0;\n" +
               "}\n";
    }

    private String getDefaultCheckerCode() {
        return "// Checker — standard 3-argument convention:\n" +
               "//   argv[1] = input file\n" +
               "//   argv[2] = expected output file (AC)\n" +
               "//   argv[3] = actual output file (contestant)\n" +
               "// Exit 0 + print \"AC\" → accepted\n" +
               "// Exit 1 + print \"WA...\" → wrong answer\n" +
               "#include <fstream>\n" +
               "#include <string>\n" +
               "#include <iostream>\n" +
               "#include <sstream>\n" +
               "using namespace std;\n\n" +
               "int main(int argc, char* argv[]) {\n" +
               "    if (argc < 4) {\n" +
               "        cerr << \"Usage: checker <input> <expected> <actual>\\n\";\n" +
               "        return 2;\n" +
               "    }\n" +
               "    // argv[1] = input (available if checker needs to read it)\n" +
               "    ifstream fe(argv[2]), fa(argv[3]);\n" +
               "    string le, la;\n" +
               "    bool ok = true;\n" +
               "    while (getline(fe, le)) {\n" +
               "        if (!getline(fa, la)) { ok = false; break; }\n" +
               "        // Trim trailing whitespace\n" +
               "        while (!le.empty() && (le.back() == ' ' || le.back() == '\\r')) le.pop_back();\n" +
               "        while (!la.empty() && (la.back() == ' ' || la.back() == '\\r')) la.pop_back();\n" +
               "        if (le != la) { ok = false; break; }\n" +
               "    }\n" +
               "    if (ok && getline(fa, la)) ok = false;\n" +
               "    cout << (ok ? \"AC\" : \"WA\") << endl;\n" +
               "    return ok ? 0 : 1;\n" +
               "}\n";
    }

    private String getDefaultACCode() {
        return "// AC Solution - correct and fast\n" +
               "#include <bits/stdc++.h>\n" +
               "using namespace std;\n\n" +
               "int main() {\n" +
               "    ios_base::sync_with_stdio(false);\n" +
               "    cin.tie(NULL);\n\n" +
               "    int n;\n" +
               "    cin >> n;\n" +
               "    vector<int> a(n);\n" +
               "    for (int& x : a) cin >> x;\n\n" +
               "    // TODO: Implement correct solution O(n log n)\n" +
               "    sort(a.begin(), a.end());\n" +
               "    cout << a[0] << \"\\n\";\n" +
               "    return 0;\n" +
               "}\n";
    }

    private String getDefaultWACode() {
        return "// WA Solution - incorrect algorithm (gives wrong answer)\n" +
               "#include <bits/stdc++.h>\n" +
               "using namespace std;\n\n" +
               "int main() {\n" +
               "    ios_base::sync_with_stdio(false);\n" +
               "    cin.tie(NULL);\n\n" +
               "    int n;\n" +
               "    cin >> n;\n" +
               "    vector<int> a(n);\n" +
               "    for (int& x : a) cin >> x;\n\n" +
               "    // TODO: Implement intentionally wrong solution\n" +
               "    // e.g., greedy that fails on certain inputs\n" +
               "    cout << a[0] << \"\\n\"; // wrong: doesn't sort\n" +
               "    return 0;\n" +
               "}\n";
    }

    private String getDefaultTLECode() {
        return "// TLE Solution - correct but slow (O(n^2) or worse)\n" +
               "#include <bits/stdc++.h>\n" +
               "using namespace std;\n\n" +
               "int main() {\n" +
               "    ios_base::sync_with_stdio(false);\n" +
               "    cin.tie(NULL);\n\n" +
               "    int n;\n" +
               "    cin >> n;\n" +
               "    vector<int> a(n);\n" +
               "    for (int& x : a) cin >> x;\n\n" +
               "    // TODO: Implement slow correct solution O(n^2)\n" +
               "    int mn = a[0];\n" +
               "    for (int i = 0; i < n; i++)\n" +
               "        for (int j = 0; j < n; j++) // unnecessary inner loop\n" +
               "            mn = min(mn, a[i]);\n" +
               "    cout << mn << \"\\n\";\n" +
               "    return 0;\n" +
               "}\n";
    }

    private String getTemplate(SourceCode.Type type, String lang) {
        if ("C++".equals(lang)) {
            switch (type) {
                case GENERATOR:   return getDefaultGeneratorCode();
                case CHECKER:     return getDefaultCheckerCode();
                case AC_SOLUTION: return getDefaultACCode();
                case WA_SOLUTION: return getDefaultWACode();
                case TLE_SOLUTION: return getDefaultTLECode();
            }
        } else if ("Java".equals(lang)) {
            return "import java.util.*;\nimport java.io.*;\n\npublic class Solution {\n" +
                   "    public static void main(String[] args) throws IOException {\n" +
                   "        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));\n" +
                   "        // TODO: implement\n" +
                   "    }\n}\n";
        }
        return "# Python solution\nimport sys\ninput = sys.stdin.readline\n\n# TODO: implement\n";
    }

    // =========================================================================
    //  AI CODE GENERATION
    // =========================================================================

    private void openAIGenerateDialog(SourceCode.Type type, JTextArea editor,
                                       JComboBox<String> langBox) {
        AICodeGenerator ai = AICodeGenerator.getInstance();

        // --- Problem description from controller ---
        model.Problem problem = AppController.getInstance().getCurrentProblem();
        String defaultDesc = (problem != null && problem.getDescription() != null
                && !problem.getDescription().isBlank())
            ? problem.getDescription()
            : "";

        // --- Build dialog ---
        JDialog dialog = new JDialog((java.awt.Frame) SwingUtilities.getWindowAncestor(this),
            "AI Generate — " + type.getDisplayName(), true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setSize(700, 520);
        dialog.setLocationRelativeTo(this);

        // Top info bar
        JPanel infoBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 6));
        infoBar.setBackground(new Color(36, 38, 52));
        JLabel lblType = new JLabel("Loại: " + type.getDisplayName());
        lblType.setForeground(new Color(100, 180, 255));
        lblType.setFont(new Font("Segoe UI", Font.BOLD, 13));
        JLabel lblLang = new JLabel("Ngôn ngữ: " + langBox.getSelectedItem());
        lblLang.setForeground(new Color(160, 210, 180));
        lblLang.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        infoBar.add(lblType);
        infoBar.add(new JLabel("|") {{ setForeground(new Color(80, 90, 110)); }});
        infoBar.add(lblLang);

        // Problem description area
        JLabel lblDesc = new JLabel("Đề bài (dán hoặc nhập mô tả bài toán):");
        lblDesc.setForeground(new Color(200, 210, 220));
        lblDesc.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblDesc.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));

        JTextArea txtDesc = new JTextArea(defaultDesc);
        txtDesc.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtDesc.setBackground(new Color(20, 22, 34));
        txtDesc.setForeground(new Color(200, 215, 230));
        txtDesc.setCaretColor(Color.WHITE);
        txtDesc.setLineWrap(true);
        txtDesc.setWrapStyleWord(true);
        txtDesc.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane scrollDesc = new JScrollPane(txtDesc);
        scrollDesc.setBorder(BorderFactory.createLineBorder(new Color(60, 70, 100)));

        JPanel centerPanel = new JPanel(new BorderLayout(4, 4));
        centerPanel.setBackground(BG_DARK);
        centerPanel.setBorder(new EmptyBorder(6, 10, 6, 10));
        centerPanel.add(lblDesc, BorderLayout.NORTH);
        centerPanel.add(scrollDesc, BorderLayout.CENTER);

        // Progress / status label
        JLabel lblStatus = new JLabel("Nhập đề bài rồi nhấn Generate.");
        lblStatus.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblStatus.setForeground(new Color(140, 155, 175));

        // Buttons
        JButton btnGenerate = new JButton("Generate");
        btnGenerate.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnGenerate.setBackground(new Color(100, 60, 160));
        btnGenerate.setForeground(Color.WHITE);
        btnGenerate.setFocusPainted(false);
        btnGenerate.setBorder(new EmptyBorder(8, 20, 8, 20));
        btnGenerate.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnCancel = new JButton("Hủy");
        btnCancel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnCancel.setBackground(new Color(60, 65, 85));
        btnCancel.setForeground(Color.WHITE);
        btnCancel.setFocusPainted(false);
        btnCancel.setBorder(new EmptyBorder(8, 16, 8, 16));
        btnCancel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnCancel.addActionListener(ev -> dialog.dispose());

        JPanel bottomPanel = new JPanel(new BorderLayout(8, 0));
        bottomPanel.setBackground(new Color(30, 32, 48));
        bottomPanel.setBorder(new EmptyBorder(8, 10, 10, 10));

        JPanel bottomLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bottomLeft.setOpaque(false);
        bottomLeft.add(lblStatus);

        JPanel bottomRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottomRight.setOpaque(false);
        bottomRight.add(btnCancel);
        bottomRight.add(btnGenerate);

        bottomPanel.add(bottomLeft, BorderLayout.WEST);
        bottomPanel.add(bottomRight, BorderLayout.EAST);

        dialog.add(infoBar, BorderLayout.NORTH);
        dialog.add(centerPanel, BorderLayout.CENTER);
        dialog.add(bottomPanel, BorderLayout.SOUTH);

        // --- Generate action ---
        btnGenerate.addActionListener(ev -> {
            String desc = txtDesc.getText().trim();
            if (desc.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Vui lòng nhập mô tả bài toán!",
                    "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String lang = (String) langBox.getSelectedItem();
            btnGenerate.setEnabled(false);
            btnGenerate.setText("Đang sinh...");
            lblStatus.setText("Đang gọi Claude AI, vui lòng chờ...");
            lblStatus.setForeground(new Color(255, 200, 80));

            // Run in background thread
            SwingWorker<String, Void> worker = new SwingWorker<>() {
                @Override
                protected String doInBackground() throws Exception {
                    return ai.generate(desc, type, lang);
                }

                @Override
                protected void done() {
                    try {
                        String code = get();
                        editor.setText(code);
                        editor.setCaretPosition(0);
                        lblStatus.setText("Sinh code thành công!");
                        lblStatus.setForeground(new Color(100, 220, 130));
                        // Close dialog after short delay
                        javax.swing.Timer t = new javax.swing.Timer(1200, x -> dialog.dispose());
                        t.setRepeats(false);
                        t.start();
                    } catch (Exception ex) {
                        String msg = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                        lblStatus.setText("Lỗi: " + msg);
                        lblStatus.setForeground(new Color(255, 90, 90));
                        btnGenerate.setEnabled(true);
                        btnGenerate.setText("Generate");
                    }
                }
            };
            worker.execute();
        });

        dialog.setVisible(true);
    }

    // =========================================================================
    //  LINE NUMBER COMPONENT
    // =========================================================================

    static class LineNumberComponent extends JComponent {
        private final JTextArea editor;
        private static final int WIDTH = 45;

        LineNumberComponent(JTextArea editor) {
            this.editor = editor;
            setPreferredSize(new Dimension(WIDTH, 0));
            editor.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e)  { repaint(); }
                public void removeUpdate(DocumentEvent e)  { repaint(); }
                public void changedUpdate(DocumentEvent e) { repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(new Color(30, 33, 48));
            g.fillRect(0, 0, getWidth(), getHeight());

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font("Consolas", Font.PLAIN, 12));
            g2.setColor(new Color(90, 105, 130));

            FontMetrics fm = g2.getFontMetrics();
            int lineHeight = editor.getFontMetrics(editor.getFont()).getHeight();
            int startLine = 1;
            int endLine = editor.getLineCount();

            for (int i = startLine; i <= endLine; i++) {
                String num = String.valueOf(i);
                int x = WIDTH - fm.stringWidth(num) - 6;
                int y = (i - 1) * lineHeight + fm.getAscent() + 2;
                g2.drawString(num, x, y);
            }
        }
    }
}
