package model;

/**
 * Model representing a single testcase with input, expected output, and validation results
 */
public class Testcase {

    public enum ValidationStatus {
        PENDING("Pending", "#888888"),
        VALID("Valid", "#00C853"),
        INVALID("Invalid", "#FF1744"),
        RUNNING("Running...", "#FF9800"),
        ERROR("Error", "#FF6D00");

        private final String displayName;
        private final String color;

        ValidationStatus(String displayName, String color) {
            this.displayName = displayName;
            this.color = color;
        }

        public String getDisplayName() { return displayName; }
        public String getColor() { return color; }
    }

    private int index;
    private String inputPath;
    private String expectedOutputPath;

    // Execution results
    private String acOutput;
    private long acTimeMs;

    private String waOutput;
    private long waTimeMs;

    private String tleOutput;
    private long tleTimeMs;
    private boolean tleTimedOut; // true nếu TLE solution thực sự bị kill do timeout

    private ValidationStatus status;
    private String validationMessage;

    public Testcase(int index, String inputPath, String expectedOutputPath) {
        this.index = index;
        this.inputPath = inputPath;
        this.expectedOutputPath = expectedOutputPath;
        this.status = ValidationStatus.PENDING;
    }

    public int getIndex() { return index; }
    public void setIndex(int index) { this.index = index; }

    public String getInputPath() { return inputPath; }
    public void setInputPath(String inputPath) { this.inputPath = inputPath; }

    public String getExpectedOutputPath() { return expectedOutputPath; }
    public void setExpectedOutputPath(String expectedOutputPath) { this.expectedOutputPath = expectedOutputPath; }

    public String getAcOutput() { return acOutput; }
    public void setAcOutput(String acOutput) { this.acOutput = acOutput; }

    public long getAcTimeMs() { return acTimeMs; }
    public void setAcTimeMs(long acTimeMs) { this.acTimeMs = acTimeMs; }

    public String getWaOutput() { return waOutput; }
    public void setWaOutput(String waOutput) { this.waOutput = waOutput; }

    public long getWaTimeMs() { return waTimeMs; }
    public void setWaTimeMs(long waTimeMs) { this.waTimeMs = waTimeMs; }

    public String getTleOutput() { return tleOutput; }
    public void setTleOutput(String tleOutput) { this.tleOutput = tleOutput; }

    public long getTleTimeMs() { return tleTimeMs; }
    public void setTleTimeMs(long tleTimeMs) { this.tleTimeMs = tleTimeMs; }

    public boolean isTleTimedOut() { return tleTimedOut; }
    public void setTleTimedOut(boolean tleTimedOut) { this.tleTimedOut = tleTimedOut; }

    public ValidationStatus getStatus() { return status; }
    public void setStatus(ValidationStatus status) { this.status = status; }

    public String getValidationMessage() { return validationMessage; }
    public void setValidationMessage(String validationMessage) { this.validationMessage = validationMessage; }

    public String getDisplayName() {
        return String.format("Test %02d", index + 1);
    }

    @Override
    public String toString() {
        return getDisplayName() + " [" + status.getDisplayName() + "]";
    }
}
