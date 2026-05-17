package model;

/**
 * Model representing a competitive programming problem
 */
public class Problem {
    private String title;
    private String description;
    private int timeLimit;      // seconds
    private int memoryLimit;    // MB
    private String inputFormat;
    private String outputFormat;
    private String constraints;
    private String imagePath;   // path to uploaded image if any

    public Problem() {
        this.timeLimit = 1;
        this.memoryLimit = 256;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTimeLimit() { return timeLimit; }
    public void setTimeLimit(int timeLimit) { this.timeLimit = timeLimit; }

    public int getMemoryLimit() { return memoryLimit; }
    public void setMemoryLimit(int memoryLimit) { this.memoryLimit = memoryLimit; }

    public String getInputFormat() { return inputFormat; }
    public void setInputFormat(String inputFormat) { this.inputFormat = inputFormat; }

    public String getOutputFormat() { return outputFormat; }
    public void setOutputFormat(String outputFormat) { this.outputFormat = outputFormat; }

    public String getConstraints() { return constraints; }
    public void setConstraints(String constraints) { this.constraints = constraints; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    @Override
    public String toString() {
        return "Problem{title='" + title + "', timeLimit=" + timeLimit + "s, memoryLimit=" + memoryLimit + "MB}";
    }
}
