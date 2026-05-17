package bus;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * OCR Service using Tess4J (Tesseract wrapper)
 * Extracts text from problem statement images
 */
public class OCRService {

    private Tesseract tesseract;
    private boolean initialized = false;
    private String lastError = "";

    // Common Tesseract data paths
    private static final List<String> TESSDATA_PATHS = Arrays.asList(
        System.getenv("TESSDATA_PREFIX") != null ? System.getenv("TESSDATA_PREFIX") : "",
        "/usr/share/tesseract-ocr/4.00/tessdata",
        "/usr/share/tesseract-ocr/tessdata",
        "/usr/local/share/tessdata",
        "C:/Program Files/Tesseract-OCR/tessdata",
        "C:/Program Files (x86)/Tesseract-OCR/tessdata",
        "/opt/homebrew/share/tessdata",
        "./tessdata"
    );

    public OCRService() {
        initializeTesseract();
    }

    private void initializeTesseract() {
        tesseract = new Tesseract();

        // Find valid tessdata directory
        String tessdataPath = findTessdataPath();
        if (tessdataPath != null) {
            tesseract.setDatapath(tessdataPath);
            System.out.println("[OCR] Using tessdata at: " + tessdataPath);
        } else {
            lastError = "Tesseract tessdata not found. Please install Tesseract OCR.";
            System.err.println("[OCR] Warning: " + lastError);
            return;
        }

        // Configure OCR settings for competitive programming problems
        tesseract.setLanguage("eng");
        tesseract.setPageSegMode(1);   // Automatic page segmentation with OSD
        tesseract.setOcrEngineMode(1); // LSTM neural net mode (best accuracy)

        // Whitelist characters useful in programming problems
        // Numbers, letters, operators, brackets, etc.
        tesseract.setVariable("tessedit_char_whitelist",
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz" +
            "0123456789 .,;:!?'\"()[]{}+-*/=<>_@#$%^&|\\~`\n\r\t");

        initialized = true;
        System.out.println("[OCR] Tesseract initialized successfully.");
    }

    private String findTessdataPath() {
        for (String path : TESSDATA_PATHS) {
            if (path == null || path.isEmpty()) continue;
            File dir = new File(path);
            if (dir.exists() && dir.isDirectory()) {
                // Check if eng.traineddata exists
                File engData = new File(dir, "eng.traineddata");
                if (engData.exists()) {
                    return path;
                }
            }
        }
        return null;
    }

    /**
     * Extract text from an image file
     * @param imagePath absolute path to the image
     * @return extracted text, or null on error
     */
    public String extractTextFromImage(String imagePath) {
        if (!initialized) {
            System.err.println("[OCR] Not initialized: " + lastError);
            return "[OCR Error] Tesseract not initialized.\n" +
                   "Please install Tesseract OCR:\n" +
                   "  Windows: https://github.com/UB-Mannheim/tesseract/wiki\n" +
                   "  Linux: sudo apt install tesseract-ocr\n" +
                   "  macOS: brew install tesseract\n\n" +
                   "Then restart the application.";
        }

        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            return "[Error] Image file not found: " + imagePath;
        }

        try {
            System.out.println("[OCR] Processing: " + imagePath);
            long startTime = System.currentTimeMillis();

            // Pre-process image for better OCR accuracy
            BufferedImage image = ImageIO.read(imageFile);
            if (image == null) {
                return "[Error] Cannot read image file. Unsupported format.";
            }

            // Apply image enhancement
            BufferedImage enhanced = enhanceImageForOCR(image);

            String result = tesseract.doOCR(enhanced);
            long elapsed = System.currentTimeMillis() - startTime;

            System.out.println("[OCR] Done in " + elapsed + "ms, extracted " + result.length() + " chars");
            return postProcessOCRText(result);

        } catch (TesseractException e) {
            String err = "[OCR Error] " + e.getMessage();
            System.err.println(err);
            return err;
        } catch (IOException e) {
            String err = "[IO Error] Cannot read image: " + e.getMessage();
            System.err.println(err);
            return err;
        }
    }

    /**
     * Enhance image contrast and sharpness for better OCR results
     */
    private BufferedImage enhanceImageForOCR(BufferedImage original) {
        int width = original.getWidth();
        int height = original.getHeight();

        // Scale up small images for better recognition
        if (width < 1000 || height < 700) {
            int newWidth = Math.max(width * 2, 1200);
            int newHeight = (int) (height * ((double) newWidth / width));
            java.awt.image.AffineTransformOp scaleOp = new java.awt.image.AffineTransformOp(
                java.awt.geom.AffineTransform.getScaleInstance(
                    (double) newWidth / width, (double) newHeight / height),
                java.awt.image.AffineTransformOp.TYPE_BILINEAR
            );
            original = scaleOp.filter(original,
                new BufferedImage(newWidth, newHeight, original.getType()));
            width = newWidth;
            height = newHeight;
        }

        // Simple contrast enhancement: stretch histogram
        BufferedImage enhanced = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = original.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;

                // Convert to grayscale with luminosity method
                int gray = (int)(0.299 * r + 0.587 * g + 0.114 * b);

                // Apply threshold to binarize (helps with printed text)
                gray = gray > 128 ? 255 : 0;

                enhanced.setRGB(x, y, (gray << 16) | (gray << 8) | gray);
            }
        }

        return enhanced;
    }

    /**
     * Clean up common OCR artifacts
     */
    private String postProcessOCRText(String raw) {
        if (raw == null) return "";

        return raw
            .replaceAll("\\r\\n", "\n")          // normalize line endings
            .replaceAll("\\r", "\n")
            .replaceAll(" {3,}", "  ")             // reduce excessive spaces
            .replaceAll("\n{4,}", "\n\n\n")        // reduce excessive blank lines
            .replaceAll("[|](?=\\d)", "1")         // pipe -> 1 near digits
            .replaceAll("(?<=\\d)[lI]", "1")       // l/I -> 1 after digits
            .trim();
    }

    /**
     * Check if OCR is available and ready
     */
    public boolean isAvailable() {
        return initialized;
    }

    public String getLastError() {
        return lastError;
    }

    /**
     * Set custom tessdata path (for user configuration)
     */
    public void setTessdataPath(String path) {
        if (path != null && !path.isEmpty()) {
            tesseract.setDatapath(path);
            initialized = true;
            lastError = "";
            System.out.println("[OCR] Updated tessdata path: " + path);
        }
    }
}
