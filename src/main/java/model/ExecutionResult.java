package model;

/**
 * Represents the result of executing a program
 */
public class ExecutionResult {

    public enum Status {
        SUCCESS, COMPILE_ERROR, RUNTIME_ERROR, TIMEOUT, MEMORY_LIMIT
    }

    private Status status;
    private String stdout;
    private String stderr;
    private long executionTimeMs;
    private int exitCode;
    private String errorMessage;

    public ExecutionResult() {}

    public ExecutionResult(Status status, String stdout, String stderr, long executionTimeMs, int exitCode) {
        this.status = status;
        this.stdout = stdout;
        this.stderr = stderr;
        this.executionTimeMs = executionTimeMs;
        this.exitCode = exitCode;
    }

    public static ExecutionResult timeout(long timeMs) {
        ExecutionResult r = new ExecutionResult();
        r.status = Status.TIMEOUT;
        r.executionTimeMs = timeMs;
        r.stdout = "";
        r.stderr = "Process killed: Time Limit Exceeded";
        r.errorMessage = "TLE: Exceeded " + timeMs + "ms";
        return r;
    }

    public static ExecutionResult error(String message) {
        ExecutionResult r = new ExecutionResult();
        r.status = Status.RUNTIME_ERROR;
        r.errorMessage = message;
        r.stdout = "";
        r.stderr = message;
        return r;
    }

    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isTimeout() { return status == Status.TIMEOUT; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getStdout() { return stdout != null ? stdout : ""; }
    public void setStdout(String stdout) { this.stdout = stdout; }

    public String getStderr() { return stderr != null ? stderr : ""; }
    public void setStderr(String stderr) { this.stderr = stderr; }

    public long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }

    public int getExitCode() { return exitCode; }
    public void setExitCode(int exitCode) { this.exitCode = exitCode; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    @Override
    public String toString() {
        return "ExecutionResult{status=" + status + ", time=" + executionTimeMs + "ms, exitCode=" + exitCode + "}";
    }
}
