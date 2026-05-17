package bus;

import model.ExecutionResult;
import model.SourceCode;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Core Execution Engine
 * Handles compilation and execution of C++/Java programs using ProcessBuilder.
 * Includes timeout management, I/O stream capture, and process lifecycle control.
 */
public class ExecutionEngine {

    private static final int DEFAULT_BUFFER_SIZE = 65536; // 64KB output buffer
    private final String workspaceDir;
    private final ExecutorService streamCopierPool;

    public ExecutionEngine(String workspaceDir) {
        this.workspaceDir = workspaceDir;
        this.streamCopierPool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "StreamCopier");
            t.setDaemon(true);
            return t;
        });
        ensureWorkspace();
    }

    private void ensureWorkspace() {
        try {
            Files.createDirectories(Paths.get(workspaceDir));
            Files.createDirectories(Paths.get(workspaceDir, "src"));
            Files.createDirectories(Paths.get(workspaceDir, "bin"));
            Files.createDirectories(Paths.get(workspaceDir, "testcases"));
        } catch (IOException e) {
            System.err.println("[Engine] Cannot create workspace: " + e.getMessage());
        }
    }

    // =========================================================================
    //  COMPILATION
    // =========================================================================

    /**
     * Compile a source code and return the path to the compiled binary
     * @param source  SourceCode model with language + code
     * @param name    base name (e.g. "generator", "ac_solution")
     * @return ExecutionResult with stderr=compile log, stdout=binary path on success
     */
    public ExecutionResult compile(SourceCode source, String name) {
        try {
            switch (source.getLanguage()) {
                case CPP:  return compileCpp(source.getCode(), name);
                case JAVA: return compileJava(source.getCode(), name);
                case PYTHON: return savePython(source.getCode(), name); // Python doesn't need compilation
                default:   return ExecutionResult.error("Unsupported language: " + source.getLanguage());
            }
        } catch (Exception e) {
            return ExecutionResult.error("Compilation failed: " + e.getMessage());
        }
    }

    private ExecutionResult compileCpp(String code, String name) throws IOException, InterruptedException {
        // Write source file
        String srcPath = Paths.get(workspaceDir, "src", name + ".cpp").toString();
        String binPath = Paths.get(workspaceDir, "bin", name + (isWindows() ? ".exe" : "")).toString();
        writeFile(srcPath, code);

        // Build command: g++ -O2 -std=c++17 -o <bin> <src>
        List<String> cmd = new ArrayList<>();
        cmd.add("g++");
        cmd.add("-O2");
        cmd.add("-std=c++17");
        cmd.add("-Wall");
        cmd.add("-o");
        cmd.add(binPath);
        cmd.add(srcPath);

        long start = System.currentTimeMillis();
        ExecutionResult result = runProcess(cmd, null, null, 30_000); // 30s compile timeout
        result.setExecutionTimeMs(System.currentTimeMillis() - start);

        if (result.getExitCode() == 0) {
            result.setStatus(ExecutionResult.Status.SUCCESS);
            result.setStdout(binPath); // stdout holds path to binary
        } else {
            result.setStatus(ExecutionResult.Status.COMPILE_ERROR);
        }
        return result;
    }

    private ExecutionResult compileJava(String code, String name) throws IOException, InterruptedException {
        // Detect class name from code
        String className = extractJavaClassName(code, name);
        String srcPath = Paths.get(workspaceDir, "src", className + ".java").toString();
        String binDir  = Paths.get(workspaceDir, "bin").toString();
        writeFile(srcPath, code);

        // Build command: javac -d <binDir> <src>
        List<String> cmd = new ArrayList<>();
        cmd.add("javac");
        cmd.add("-d");
        cmd.add(binDir);
        cmd.add("-encoding");
        cmd.add("UTF-8");
        cmd.add(srcPath);

        long start = System.currentTimeMillis();
        ExecutionResult result = runProcess(cmd, null, null, 30_000);
        result.setExecutionTimeMs(System.currentTimeMillis() - start);

        if (result.getExitCode() == 0) {
            result.setStatus(ExecutionResult.Status.SUCCESS);
            // Store className so runner knows what to invoke
            result.setStdout(className);
        } else {
            result.setStatus(ExecutionResult.Status.COMPILE_ERROR);
        }
        return result;
    }

    private ExecutionResult savePython(String code, String name) throws IOException {
        String srcPath = Paths.get(workspaceDir, "src", name + ".py").toString();
        writeFile(srcPath, code);
        ExecutionResult result = new ExecutionResult();
        result.setStatus(ExecutionResult.Status.SUCCESS);
        result.setStdout(srcPath);
        result.setStderr("");
        result.setExitCode(0);
        result.setExecutionTimeMs(0);
        return result;
    }

    // =========================================================================
    //  EXECUTION
    // =========================================================================

    /**
     * Run a compiled program with stdin input and a timeout
     * @param source         SourceCode (must be compiled)
     * @param compiledTarget binary path (CPP) or className (Java) from compile result
     * @param stdinContent   content to feed to stdin (null = no input)
     * @param timeLimitMs    kill process if it exceeds this many milliseconds
     * @return ExecutionResult with stdout, stderr, time, and status
     */
    public ExecutionResult run(SourceCode source, String compiledTarget,
                                String stdinContent, long timeLimitMs) {
        try {
            List<String> cmd = buildRunCommand(source, compiledTarget);
            return runProcess(cmd, stdinContent, Paths.get(workspaceDir, "bin").toString(), timeLimitMs);
        } catch (Exception e) {
            return ExecutionResult.error("Execution error: " + e.getMessage());
        }
    }

    /**
     * Run a compiled program with input from a file
     */
    public ExecutionResult runWithFile(SourceCode source, String compiledTarget,
                                        String inputFilePath, long timeLimitMs) {
        try {
            String inputContent = inputFilePath != null ? readFile(inputFilePath) : null;
            return run(source, compiledTarget, inputContent, timeLimitMs);
        } catch (IOException e) {
            return ExecutionResult.error("Cannot read input file: " + e.getMessage());
        }
    }

    private List<String> buildRunCommand(SourceCode source, String compiledTarget) {
        List<String> cmd = new ArrayList<>();
        switch (source.getLanguage()) {
            case CPP:
                cmd.add(compiledTarget); // direct binary
                break;
            case JAVA:
                cmd.add("java");
                cmd.add("-Xmx256m");   // memory limit (must be before -cp)
                cmd.add("-cp");
                cmd.add(Paths.get(workspaceDir, "bin").toString());
                cmd.add(compiledTarget); // class name
                break;
            case PYTHON:
                cmd.add("python3");
                cmd.add(compiledTarget); // .py file path
                break;
        }
        return cmd;
    }

    // =========================================================================
    //  PROCESS RUNNER (CORE)
    // =========================================================================

    /**
     * Core process execution with full I/O capture and timeout enforcement.
     * This is the heart of the engine — all compile/run calls go through here.
     */
    private ExecutionResult runProcess(List<String> command, String stdinContent,
                                        String workDir, long timeLimitMs) {
        Process process = null;
        long startTime = System.currentTimeMillis();

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.redirectErrorStream(false); // keep stdout and stderr separate

            if (workDir != null) {
                pb.directory(new File(workDir));
            } else {
                pb.directory(new File(workspaceDir));
            }

            // Inherit PATH from environment
            pb.environment().put("PATH", System.getenv("PATH") != null
                ? System.getenv("PATH") : "/usr/local/bin:/usr/bin:/bin");

            process = pb.start();
            final Process finalProcess = process;

            // --- Feed stdin asynchronously to avoid deadlock ---
            if (stdinContent != null && !stdinContent.isEmpty()) {
                final String input = stdinContent;
                streamCopierPool.submit(() -> {
                    try (OutputStream os = finalProcess.getOutputStream()) {
                        os.write(input.getBytes(StandardCharsets.UTF_8));
                        os.flush();
                    } catch (IOException ignored) {}
                });
            } else {
                // Close stdin immediately if no input
                process.getOutputStream().close();
            }

            // --- Capture stdout and stderr asynchronously ---
            ByteArrayOutputStream stdoutBuf = new ByteArrayOutputStream();
            ByteArrayOutputStream stderrBuf = new ByteArrayOutputStream();

            Future<?> stdoutFuture = streamCopierPool.submit(
                new StreamCopier(finalProcess.getInputStream(), stdoutBuf, DEFAULT_BUFFER_SIZE));
            Future<?> stderrFuture = streamCopierPool.submit(
                new StreamCopier(finalProcess.getErrorStream(), stderrBuf, DEFAULT_BUFFER_SIZE));

            // --- Wait with timeout ---
            boolean finished = process.waitFor(timeLimitMs, TimeUnit.MILLISECONDS);
            long elapsed = System.currentTimeMillis() - startTime;

            if (!finished) {
                // TIMEOUT: kill entire process tree
                process.destroyForcibly();
                stdoutFuture.cancel(true);
                stderrFuture.cancel(true);
                System.out.println("[Engine] Process killed (TLE): " + command.get(0));
                return ExecutionResult.timeout(elapsed);
            }

            // Wait for stream copiers to finish (max 2s extra)
            try { stdoutFuture.get(2, TimeUnit.SECONDS); } catch (Exception ignored) {}
            try { stderrFuture.get(2, TimeUnit.SECONDS); } catch (Exception ignored) {}

            int exitCode = process.exitValue();
            String stdout = stdoutBuf.toString(StandardCharsets.UTF_8);
            String stderr = stderrBuf.toString(StandardCharsets.UTF_8);

            ExecutionResult result = new ExecutionResult();
            result.setStdout(stdout);
            result.setStderr(stderr);
            result.setExecutionTimeMs(elapsed);
            result.setExitCode(exitCode);
            result.setStatus(exitCode == 0 ? ExecutionResult.Status.SUCCESS
                                           : ExecutionResult.Status.RUNTIME_ERROR);
            return result;

        } catch (IOException e) {
            long elapsed = System.currentTimeMillis() - startTime;
            System.err.println("[Engine] IOException: " + e.getMessage());
            // Check if executable not found
            if (e.getMessage() != null && e.getMessage().contains("No such file")) {
                return ExecutionResult.error("Executable not found: " + command.get(0) +
                    "\nMake sure the compiler/runtime is installed and in PATH.");
            }
            return ExecutionResult.error("IO Error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ExecutionResult.error("Execution interrupted.");
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    // =========================================================================
    //  CHECKER INTEGRATION
    // =========================================================================

    /**
     * Run a checker binary with the standard 3-argument convention:
     *   checker <input_file> <expected_output_file> <actual_output_file>
     *
     * Returns an ExecutionResult where:
     *   - isSuccess() + stdout starts with "AC" → checker accepted
     *   - isSuccess() + stdout starts with "WA" → checker rejected
     *   - anything else                          → checker error / crash
     *
     * @param checkerBin   path to compiled checker binary
     * @param inputPath    path to .inp file
     * @param expectedPath path to .out file (AC expected output)
     * @param actualPath   path to contestant's actual output file
     * @return ExecutionResult (stdout = checker verdict line, e.g. "AC" or "WA: ...")
     */
    public ExecutionResult runChecker(String checkerBin,
                                       String inputPath,
                                       String expectedPath,
                                       String actualPath) {
        List<String> cmd = new ArrayList<>();
        cmd.add(checkerBin);
        cmd.add(inputPath);
        cmd.add(expectedPath);
        cmd.add(actualPath);
        try {
            return runProcess(cmd, null, null, 10_000); // 10s checker timeout
        } catch (Exception e) {
            return ExecutionResult.error("Checker error: " + e.getMessage());
        }
    }

    // =========================================================================
    //  GENERATOR INTEGRATION
    // =========================================================================

    /**
     * Run the generator with a seed to produce a testcase input
     * @param source         compiled generator source
     * @param compiledTarget binary/class for generator
     * @param seed           random seed for this test
     * @param timeLimitMs    generator timeout
     * @return the generated input as string
     */
    public ExecutionResult runGenerator(SourceCode source, String compiledTarget,
                                         int seed, long timeLimitMs) {
        // Pass seed as command line argument (convention: generator receives seed on argv)
        List<String> cmd = buildRunCommand(source, compiledTarget);
        cmd.add(String.valueOf(seed));

        try {
            return runProcess(cmd, null, Paths.get(workspaceDir, "bin").toString(), timeLimitMs);
        } catch (Exception e) {
            return ExecutionResult.error("Generator error: " + e.getMessage());
        }
    }

    // =========================================================================
    //  UTILITIES
    // =========================================================================

    private String extractJavaClassName(String code, String fallback) {
        // Regex to find "public class Xxx" or "class Xxx"
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile("(?:public\\s+)?class\\s+(\\w+)")
            .matcher(code);
        return m.find() ? m.group(1) : fallback;
    }

    private void writeFile(String path, String content) throws IOException {
        Files.createDirectories(Paths.get(path).getParent());
        Files.writeString(Paths.get(path), content, StandardCharsets.UTF_8);
    }

    private String readFile(String path) throws IOException {
        return Files.readString(Paths.get(path), StandardCharsets.UTF_8);
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    public String getWorkspaceDir() { return workspaceDir; }

    public void shutdown() {
        streamCopierPool.shutdownNow();
    }

    // =========================================================================
    //  INNER CLASS: Stream Copier
    // =========================================================================

    /**
     * Runnable that copies bytes from an InputStream to a ByteArrayOutputStream.
     * Runs in a separate thread to prevent deadlock on process I/O.
     */
    private static class StreamCopier implements Runnable {
        private final InputStream in;
        private final ByteArrayOutputStream out;
        private final int maxBytes;

        StreamCopier(InputStream in, ByteArrayOutputStream out, int maxBytes) {
            this.in = in;
            this.out = out;
            this.maxBytes = maxBytes;
        }

        @Override
        public void run() {
            try {
                byte[] buf = new byte[4096];
                int bytesRead;
                int totalRead = 0;
                while ((bytesRead = in.read(buf)) != -1) {
                    totalRead += bytesRead;
                    if (totalRead <= maxBytes) {
                        out.write(buf, 0, bytesRead);
                    }
                    // Silently drop output beyond maxBytes to prevent OOM
                }
            } catch (IOException ignored) {
                // Stream closed by process death — normal
            }
        }
    }
}
