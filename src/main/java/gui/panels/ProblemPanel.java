package gui.panels;

import bus.AppController;
import model.Problem;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;

/**
 * Panel 1: Problem Statement Management
 * - Direct text input
 * - Image upload + OCR extraction
 * - Problem metadata (title, time limit, memory limit)
 */
public class ProblemPanel extends JPanel {

    private JTextField txtTitle;
    private JSpinner spinnerTimeLimit;
    private JSpinner spinnerMemoryLimit;
    private JTextArea txtDescription;
    private JLabel lblImagePreview;
    private JLabel lblImageStatus;
    private JButton btnUploadImage;
    private JButton btnExtractOCR;
    private JButton btnClearImage;
    private String currentImagePath;

    private static final Color BG_DARK  = new Color(28, 30, 42);
    private static final Color BG_PANEL = new Color(36, 38, 52);
    private static final Color BG_INPUT = new Color(45, 48, 65);
    private static final Color ACCENT   = new Color(100, 180, 255);
    private static final Color TEXT_FG  = new Color(220, 225, 235);
    private static final Color TEXT_DIM = new Color(140, 155, 175);

    public ProblemPanel() {
        setBackground(BG_DARK);
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildMetaRow(), BorderLayout.NORTH);
        add(buildCenterSplit(), BorderLayout.CENTER);
    }

    // =========================================================================
    //  META ROW (title, time, memory)
    // =========================================================================

    private JPanel buildMetaRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        row.setBackground(BG_DARK);

        // Title
        txtTitle = new JTextField("Problem Title", 30);
        styleTextField(txtTitle);
        row.add(makeLabel("Problem Title:"));
        row.add(txtTitle);

        // Time limit
        spinnerTimeLimit = new JSpinner(new SpinnerNumberModel(1, 1, 30, 1));
        styleSpinner(spinnerTimeLimit);
        row.add(makeLabel("Time Limit (s):"));
        row.add(spinnerTimeLimit);

        // Memory limit
        spinnerMemoryLimit = new JSpinner(new SpinnerNumberModel(256, 32, 2048, 64));
        styleSpinner(spinnerMemoryLimit);
        row.add(makeLabel("Memory (MB):"));
        row.add(spinnerMemoryLimit);

        // Sync button
        JButton btnSync = new JButton("Apply");
        styleButton(btnSync, new Color(50, 160, 100));
        btnSync.addActionListener(e -> syncToController());
        row.add(btnSync);

        return row;
    }

    // =========================================================================
    //  CENTER: TEXT AREA + IMAGE PANEL SIDE BY SIDE
    // =========================================================================

    private JSplitPane buildCenterSplit() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            buildTextPanel(), buildImagePanel());
        split.setResizeWeight(0.6);
        split.setDividerSize(6);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        return split;
    }

    private JPanel buildTextPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(BG_DARK);
        panel.setBorder(createTitledBorder("Problem Statement (Direct Input)"));

        txtDescription = new JTextArea();
        txtDescription.setFont(new Font("Consolas", Font.PLAIN, 13));
        txtDescription.setBackground(BG_INPUT);
        txtDescription.setForeground(TEXT_FG);
        txtDescription.setCaretColor(ACCENT);
        txtDescription.setLineWrap(true);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setTabSize(4);
        txtDescription.setText("Enter problem description here...\n\nOr use the image panel on the right to extract text via OCR.");

        JScrollPane scroll = new JScrollPane(txtDescription);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(60, 70, 90)));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildImagePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(BG_DARK);
        panel.setBorder(createTitledBorder("Image Upload & OCR Extraction"));

        // Image preview area
        lblImagePreview = new JLabel("Drop image here or click Upload", SwingConstants.CENTER);
        lblImagePreview.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        lblImagePreview.setForeground(TEXT_DIM);
        lblImagePreview.setBackground(BG_PANEL);
        lblImagePreview.setOpaque(true);
        lblImagePreview.setBorder(BorderFactory.createDashedBorder(
            new Color(80, 100, 140), 4, 4, 4, true));
        lblImagePreview.setPreferredSize(new Dimension(350, 260));

        // Drag-and-drop support
        setupDragAndDrop(lblImagePreview);

        JScrollPane imgScroll = new JScrollPane(lblImagePreview);
        imgScroll.setBorder(null);
        imgScroll.setBackground(BG_PANEL);

        // Status label
        lblImageStatus = new JLabel("No image loaded");
        lblImageStatus.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblImageStatus.setForeground(TEXT_DIM);

        // Buttons
        btnUploadImage = new JButton("Upload Image");
        btnExtractOCR  = new JButton("Extract Text (OCR)");
        btnClearImage  = new JButton("Clear");

        styleButton(btnUploadImage, new Color(50, 100, 180));
        styleButton(btnExtractOCR, new Color(80, 160, 60));
        styleButton(btnClearImage, new Color(160, 60, 60));

        btnExtractOCR.setEnabled(false);
        btnClearImage.setEnabled(false);

        btnUploadImage.addActionListener(e -> uploadImage());
        btnExtractOCR.addActionListener(e -> runOCR());
        btnClearImage.addActionListener(e -> clearImage());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btnRow.setBackground(BG_DARK);
        btnRow.add(btnUploadImage);
        btnRow.add(btnExtractOCR);
        btnRow.add(btnClearImage);

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.setBackground(BG_DARK);
        statusRow.add(btnRow, BorderLayout.CENTER);
        statusRow.add(lblImageStatus, BorderLayout.EAST);

        // OCR tip
        JLabel tip = new JLabel("<html><i>Tip: Clear, high-contrast images give best OCR results. " +
            "PNG/JPEG supported. Requires Tesseract installed.</i></html>");
        tip.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        tip.setForeground(TEXT_DIM);

        panel.add(imgScroll, BorderLayout.CENTER);
        panel.add(statusRow, BorderLayout.SOUTH);

        JPanel outer = new JPanel(new BorderLayout(0, 6));
        outer.setBackground(BG_DARK);
        outer.add(panel, BorderLayout.CENTER);
        outer.add(tip, BorderLayout.SOUTH);
        return outer;
    }

    // =========================================================================
    //  ACTIONS
    // =========================================================================

    private void uploadImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Images (PNG, JPG, BMP, TIFF)", "png", "jpg", "jpeg", "bmp", "tiff", "tif"));
        fc.setDialogTitle("Select Problem Image");

        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            loadImageFile(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void loadImageFile(String path) {
        try {
            currentImagePath = path;
            BufferedImage img = ImageIO.read(new File(path));
            if (img == null) {
                lblImageStatus.setText("Cannot read image file.");
                return;
            }

            // Scale to fit preview
            int maxW = 380, maxH = 280;
            double scale = Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight());
            int w = (int)(img.getWidth() * scale);
            int h = (int)(img.getHeight() * scale);
            Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);

            lblImagePreview.setIcon(new ImageIcon(scaled));
            lblImagePreview.setText(null);
            lblImageStatus.setText("Loaded: " + new File(path).getName() +
                " (" + img.getWidth() + "x" + img.getHeight() + ")");
            lblImageStatus.setForeground(new Color(100, 200, 120));
            btnExtractOCR.setEnabled(true);
            btnClearImage.setEnabled(true);

        } catch (Exception e) {
            lblImageStatus.setText("Error: " + e.getMessage());
            lblImageStatus.setForeground(new Color(255, 100, 100));
        }
    }

    private void runOCR() {
        if (currentImagePath == null) return;

        btnExtractOCR.setEnabled(false);
        btnExtractOCR.setText("Extracting...");
        lblImageStatus.setText("OCR in progress...");
        lblImageStatus.setForeground(new Color(255, 200, 80));

        // Run OCR in background thread to keep UI responsive
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() {
                return AppController.getInstance().extractTextFromImage(currentImagePath);
            }

            @Override
            protected void done() {
                try {
                    String text = get();
                    if (text != null && !text.startsWith("[")) {
                        // Append extracted text to description
                        String existing = txtDescription.getText();
                        if (existing.startsWith("Enter problem description")) {
                            txtDescription.setText(text);
                        } else {
                            txtDescription.setText(existing + "\n\n--- OCR Extracted ---\n" + text);
                        }
                        lblImageStatus.setText("OCR complete — " + text.length() + " characters extracted.");
                        lblImageStatus.setForeground(new Color(100, 200, 120));
                    } else {
                        lblImageStatus.setText("OCR returned: " + (text != null ? text.substring(0, Math.min(60, text.length())) : "null"));
                        lblImageStatus.setForeground(new Color(255, 100, 100));
                        if (text != null) txtDescription.setText(text);
                    }
                } catch (Exception e) {
                    lblImageStatus.setText("OCR error: " + e.getMessage());
                } finally {
                    btnExtractOCR.setEnabled(true);
                    btnExtractOCR.setText("Extract Text (OCR)");
                }
            }
        };
        worker.execute();
    }

    private void clearImage() {
        currentImagePath = null;
        lblImagePreview.setIcon(null);
        lblImagePreview.setText("Drop image here or click Upload");
        lblImageStatus.setText("No image loaded");
        lblImageStatus.setForeground(TEXT_DIM);
        btnExtractOCR.setEnabled(false);
        btnClearImage.setEnabled(false);
    }

    private void setupDragAndDrop(JLabel target) {
        new DropTarget(target, new DropTargetListener() {
            public void dragEnter(DropTargetDragEvent e) {
                target.setBorder(BorderFactory.createLineBorder(ACCENT, 3));
            }
            public void dragExit(DropTargetEvent e) {
                target.setBorder(BorderFactory.createDashedBorder(
                    new Color(80, 100, 140), 4, 4, 4, true));
            }
            public void dragOver(DropTargetDragEvent e) {}
            public void dropActionChanged(DropTargetDragEvent e) {}
            public void drop(DropTargetDropEvent e) {
                try {
                    e.acceptDrop(DnDConstants.ACTION_COPY);
                    List<File> files = (List<File>) e.getTransferable()
                        .getTransferData(DataFlavor.javaFileListFlavor);
                    if (!files.isEmpty()) {
                        loadImageFile(files.get(0).getAbsolutePath());
                    }
                    target.setBorder(BorderFactory.createDashedBorder(
                        new Color(80, 100, 140), 4, 4, 4, true));
                } catch (Exception ex) {
                    lblImageStatus.setText("Drop error: " + ex.getMessage());
                }
            }
        });
    }

    // =========================================================================
    //  SYNC
    // =========================================================================

    public void syncToController() {
        Problem p = AppController.getInstance().getCurrentProblem();
        p.setTitle(txtTitle.getText().trim());
        p.setTimeLimit((Integer) spinnerTimeLimit.getValue());
        p.setMemoryLimit((Integer) spinnerMemoryLimit.getValue());
        p.setDescription(txtDescription.getText());
        if (currentImagePath != null) p.setImagePath(currentImagePath);
    }

    public void loadFromController() {
        Problem p = AppController.getInstance().getCurrentProblem();
        if (p.getTitle() != null) txtTitle.setText(p.getTitle());
        spinnerTimeLimit.setValue(p.getTimeLimit());
        spinnerMemoryLimit.setValue(p.getMemoryLimit());
        if (p.getDescription() != null) txtDescription.setText(p.getDescription());
    }

    // =========================================================================
    //  STYLE HELPERS
    // =========================================================================

    private void styleTextField(JTextField f) {
        f.setBackground(BG_INPUT);
        f.setForeground(TEXT_FG);
        f.setCaretColor(ACCENT);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(70, 85, 110)),
            new EmptyBorder(4, 8, 4, 8)));
    }

    private void styleSpinner(JSpinner s) {
        s.setBackground(BG_INPUT);
        s.setForeground(TEXT_FG);
        s.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        s.setPreferredSize(new Dimension(80, 28));
    }

    private void styleButton(JButton b, Color bg) {
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(bg.darker()),
            new EmptyBorder(5, 14, 5, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private JLabel makeLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(TEXT_DIM);
        return lbl;
    }

    private TitledBorder createTitledBorder(String title) {
        TitledBorder border = BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(65, 80, 110), 1), title);
        border.setTitleFont(new Font("Segoe UI", Font.BOLD, 13));
        border.setTitleColor(ACCENT);
        return border;
    }
}
