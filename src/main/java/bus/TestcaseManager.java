package bus;

import model.*;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Business Logic for Testcase Generation and Validation.
 * Orchestrates the Generator → AC → WA → TLE pipeline.
 */
public class TestcaseManager {

    private final ExecutionEngine engine;
    private final String testcaseDir;
    private List<Testcase> testcases;

    // Compiled targets (set after successful compile)
    private String generatorTarget;
    private String checkerTarget;   // path to compiled checker binary
    private String acTarget;
    private String waTarget;
    private String tleTarget;

    // Compiled source references
    private SourceCode generatorSource;
    private SourceCode acSource;
    private SourceCode waSource;
    private SourceCode tleSource;

    public interface ProgressListener {
        void onProgress(int current, int total, String message);
        void onTestcaseResult(Testcase tc);
        void onError(String message);
        void onComplete(List<Testcase> results);
    }

    public TestcaseManager(ExecutionEngine engine) {
        this.engine = engine;
        this.testcaseDir = Paths.get(engine.getWorkspaceDir(), "testcases").toString();
        this.testcases = new ArrayList<>();
        ensureDir(testcaseDir);
    }

    // =========================================================================
    //  COMPILE ALL SOURCES
    // =========================================================================

    public CompileReport compileAll(SourceCode generator, SourceCode checker,
                                     SourceCode ac, SourceCode wa, SourceCode tle) {
        CompileReport report = new CompileReport();

        System.out.println("[Manager] Compiling all sources...");

        if (generator != null && !generator.getCode().isBlank()) {
            ExecutionResult r = engine.compile(generator, "generator");
            report.generatorResult = r;
            if (r.isSuccess()) { generatorTarget = r.getStdout(); generatorSource = generator; }
        }

        if (checker != null && !checker.getCode().isBlank()) {
            ExecutionResult r = engine.compile(checker, "checker");
            report.checkerResult = r;
            if (r.isSuccess()) { checkerTarget = r.getStdout(); }
        }

        if (ac != null && !ac.getCode().isBlank()) {
            ExecutionResult r = engine.compile(ac, "ac_solution");
            report.acResult = r;
            if (r.isSuccess()) { acTarget = r.getStdout(); acSource = ac; }
        }

        if (wa != null && !wa.getCode().isBlank()) {
            ExecutionResult r = engine.compile(wa, "wa_solution");
            report.waResult = r;
            if (r.isSuccess()) { waTarget = r.getStdout(); waSource = wa; }
        }

        if (tle != null && !tle.getCode().isBlank()) {
            ExecutionResult r = engine.compile(tle, "tle_solution");
            report.tleResult = r;
            if (r.isSuccess()) { tleTarget = r.getStdout(); tleSource = tle; }
        }

        return report;
    }

    // =========================================================================
    //  TESTCASE GENERATION
    // =========================================================================

    /**
     * Generate testcases using the generator, validate with AC/WA/TLE solutions.
     * Runs in background — uses listener for progress callbacks.
     */
    public void generateAndValidate(int count, int startSeed, int timeLimitSeconds,
                                     ProgressListener listener) {
        new Thread(() -> {
            testcases.clear();
            clearTestcaseDir();

            long tlMs = timeLimitSeconds * 1000L;

            for (int i = 0; i < count; i++) {
                int seed = startSeed + i;
                listener.onProgress(i, count, "Generating test " + (i + 1) + "/" + count +
                                               " (seed=" + seed + ")...");

                Testcase tc = new Testcase(i, null, null);
                tc.setStatus(Testcase.ValidationStatus.RUNNING);
                testcases.add(tc);

                try {
                    // 1. Generate input
                    String inputContent = generateInput(seed, tlMs, tc);
                    if (inputContent == null) continue;

                    // 2. Run AC solution → expected output (timeout quản lý bên trong runAC)
                    String acOut = runAC(inputContent, tlMs, tc);
                    if (acOut == null) continue;

                    // 3. Save .inp and .out files
                    String inpPath = saveTestFile(i, "inp", inputContent);
                    String outPath = saveTestFile(i, "out", acOut);
                    tc.setInputPath(inpPath);
                    tc.setExpectedOutputPath(outPath);

                    // 4. Run WA and TLE solutions
                    runWA(inputContent, tlMs, tc);
                    runTLE(inputContent, tlMs, tc);

                    // 5. Validate the testcase
                    validateTestcase(tc, timeLimitSeconds, inputContent);

                } catch (Exception e) {
                    tc.setStatus(Testcase.ValidationStatus.ERROR);
                    tc.setValidationMessage("Unexpected error: " + e.getMessage());
                    listener.onError("Test " + (i + 1) + " error: " + e.getMessage());
                }

                listener.onTestcaseResult(tc);
            }

            listener.onProgress(count, count, "Done! Generated " + count + " testcases.");
            listener.onComplete(Collections.unmodifiableList(testcases));
        }, "TestGenerator").start();
    }

    private String generateInput(int seed, long tlMs, Testcase tc) {
        if (generatorSource == null || generatorTarget == null) {
            tc.setStatus(Testcase.ValidationStatus.ERROR);
            tc.setValidationMessage("Generator not compiled.");
            return null;
        }
        ExecutionResult r = engine.runGenerator(generatorSource, generatorTarget, seed, tlMs);
        if (!r.isSuccess()) {
            tc.setStatus(Testcase.ValidationStatus.ERROR);
            tc.setValidationMessage("Generator failed: " + r.getStderr());
            return null;
        }
        return r.getStdout();
    }

    /**
     * Chay nhieu lan va tra ve ket qua voi MEDIAN execution time.
     * Giam thieu anh huong cua JVM warmup va OS scheduling noise.
     */
    private ExecutionResult runMedian(SourceCode src, String target, String input, long timeoutMs, int runs) {
        List<Long> times = new ArrayList<>();
        ExecutionResult first = null;
        for (int i = 0; i < runs; i++) {
            ExecutionResult r = engine.run(src, target, input, timeoutMs);
            if (first == null) first = r;
            if (r.isTimeout() || !r.isSuccess()) return r; // fail-fast
            times.add(r.getExecutionTimeMs());
        }
        Collections.sort(times);
        long median = times.get(times.size() / 2);
        first.setExecutionTimeMs(median); return first;
    }

    private String runAC(String input, long tlMs, Testcase tc) {
        if (acSource == null || acTarget == null) {
            tc.setStatus(Testcase.ValidationStatus.ERROR);
            tc.setValidationMessage("AC solution not compiled.");
            return null;
        }
        // Cho AC 3x time limit để chạy (đủ rộng rãi mà không quá chậm)
        long generousTimeout = tlMs * 3;
        ExecutionResult r = engine.run(acSource, acTarget, input, generousTimeout);
        tc.setAcTimeMs(r.getExecutionTimeMs());
        tc.setAcOutput(r.getStdout());

        if (r.isTimeout()) {
            tc.setStatus(Testcase.ValidationStatus.ERROR);
            tc.setValidationMessage("AC TLE ngay ca voi " + (generousTimeout / 1000) + "s — fix AC code.");
            return null;
        }
        if (!r.isSuccess()) {
            tc.setStatus(Testcase.ValidationStatus.ERROR);
            tc.setValidationMessage("AC solution runtime error: " + r.getStderr());
            return null;
        }
        return r.getStdout();
    }

    private void runWA(String input, long tlMs, Testcase tc) {
        if (waSource == null || waTarget == null) return;
        // Use median of 3 runs to reduce OS scheduling noise on timing
        ExecutionResult r = runMedian(waSource, waTarget, input, tlMs, 3);
        tc.setWaTimeMs(r.getExecutionTimeMs());
        tc.setWaOutput(r.getStdout());
    }

    private void runTLE(String input, long tlMs, Testcase tc) {
        if (tleSource == null || tleTarget == null) return;
        // Single run with exact time limit — if it truly TLEs it will be killed.
        // Do NOT use runMedian here: a TLE run that gets killed on first attempt
        // must not be retried (wastes time and median logic returns early on timeout).
        ExecutionResult r = engine.run(tleSource, tleTarget, input, tlMs);
        tc.setTleTimeMs(r.getExecutionTimeMs());
        tc.setTleOutput(r.getStdout());
        tc.setTleTimedOut(r.isTimeout());
    }

    // =========================================================================
    //  CHECKER VERDICT HELPER
    // =========================================================================

    /**
     * Write actualOutput to a temp file and call the checker binary.
     * Returns "AC", "WA", or "ERROR:<msg>".
     * Returns null if no checker is configured.
     */
    private String runCheckerVerdict(Testcase tc, String actualOutput) {
        if (checkerTarget == null || tc.getInputPath() == null || tc.getExpectedOutputPath() == null) {
            return null;
        }
        try {
            // Write actual output to a temp file beside the testcase files
            String actualPath = tc.getInputPath().replace(".inp", ".actual");
            Files.writeString(Paths.get(actualPath), actualOutput != null ? actualOutput : "",
                StandardCharsets.UTF_8);

            ExecutionResult r = engine.runChecker(
                checkerTarget,
                tc.getInputPath(),
                tc.getExpectedOutputPath(),
                actualPath);

            // Clean up temp file
            try { Files.deleteIfExists(Paths.get(actualPath)); } catch (IOException ignored) {}

            if (!r.isSuccess()) {
                return "ERROR:checker crashed (exit " + r.getExitCode() + ")";
            }
            String verdict = r.getStdout().trim();
            // Checker convention: exit 0 + "AC" → accepted, exit 1 + "WA..." → wrong
            if (r.getExitCode() == 0 && verdict.toUpperCase().startsWith("AC")) return "AC";
            if (verdict.toUpperCase().startsWith("WA")) return "WA:" + verdict.substring(2).trim();
            // Fallback: use exit code
            return r.getExitCode() == 0 ? "AC" : "WA";
        } catch (IOException e) {
            return "ERROR:" + e.getMessage();
        }
    }

    // =========================================================================
    //  VALIDATION LOGIC
    // =========================================================================

    private void validateTestcase(Testcase tc, int timeLimitSeconds, String inputContent) {
        long tlMs = timeLimitSeconds * 1000L;
        List<String> issues = new ArrayList<>();
        List<String> skipNotes = new ArrayList<>();

        int inputSize = inputContent != null ? inputContent.trim().length() : 0;
        boolean hasChecker = checkerTarget != null;

        // ----------------------------------------------------------------
        // Rule 1: AC must pass within time limit
        // Tolerance 2x để tránh false-INVALID do JVM warmup và OS noise.
        // ----------------------------------------------------------------
        long tlMsWithTolerance = tlMs * 2;
        if (tc.getAcTimeMs() > tlMsWithTolerance) {
            issues.add("AC solution exceeded time limit ("
                + tc.getAcTimeMs() + "ms > " + tlMs + "ms, tolerance=" + tlMsWithTolerance + "ms)");
        }

        // ----------------------------------------------------------------
        // Rule 2: TLE solution must actually TLE (if provided)
        // ----------------------------------------------------------------
        if (tleSource != null && tleTarget != null) {
            long acMs  = tc.getAcTimeMs();
            long tleMs = tc.getTleTimeMs();

            boolean inputTooSmall    = inputSize < 200;
            boolean acTooFast        = acMs > 0 && acMs < 50;
            boolean ratioTooClose    = tleMs > 0 && acMs > 0 && tleMs < acMs * 1.5;
            boolean sufficientlyHard = tleMs > tlMs * 0.6;
            boolean tleActuallyTLE   = tc.isTleTimedOut();

            boolean tleSkipped = inputTooSmall || acTooFast || ratioTooClose
                                  || sufficientlyHard || tleActuallyTLE;

            if (tleSkipped) {
                String reason;
                if (tleActuallyTLE)        reason = "TLE solution bị kill đúng cách";
                else if (inputTooSmall)    reason = "input nhỏ (" + inputSize + " bytes < 200)";
                else if (acTooFast)        reason = "AC quá nhanh (" + acMs + "ms) — testcase nhỏ";
                else if (sufficientlyHard) reason = "TLE=" + tleMs + "ms > 40% limit → đủ áp lực";
                else                       reason = "TLE(" + tleMs + "ms) / AC(" + acMs + "ms) < 1.5x";
                skipNotes.add("TLE skipped: " + reason);
            } else if (tleMs > 0 && tleMs <= tlMs) {
                issues.add("TLE solution passed within time limit (" + tleMs + "ms ≤ " + tlMs + "ms) — testcase may be too weak");
            }
        }

        // ----------------------------------------------------------------
        // Rule 3: WA solution — verify output correctness
        // Nếu có checker: dùng checker để phán AC/WA (hỗ trợ multiple valid outputs).
        // Không có checker: string compare normalised output.
        // Không bao giờ mark INVALID vì WA ra đúng — chỉ ghi chú.
        // ----------------------------------------------------------------
        if (waSource != null && waTarget != null
                && tc.getWaOutput() != null && tc.getAcOutput() != null) {

            if (hasChecker) {
                String verdict = runCheckerVerdict(tc, tc.getWaOutput());
                if (verdict == null || verdict.startsWith("ERROR")) {
                    skipNotes.add("WA checker: " + (verdict != null ? verdict : "no checker"));
                } else if (verdict.startsWith("WA")) {
                    skipNotes.add("WA: DIFF OK (checker xác nhận WA sai — testcase tốt)");
                } else {
                    skipNotes.add("WA: SAME (checker chấp nhận WA output — bình thường)");
                }
            } else {
                String normalizedAC = normalizeOutput(tc.getAcOutput());
                String normalizedWA = normalizeOutput(tc.getWaOutput());
                if (!normalizedAC.equals(normalizedWA)) {
                    skipNotes.add("WA: DIFF OK (testcase bẫy được WA solution)");
                } else {
                    skipNotes.add("WA: SAME (WA ra đúng trên testcase này — bình thường)");
                }
            }
        }

        // ----------------------------------------------------------------
        // Finalize status
        // ----------------------------------------------------------------
        String acNote = "AC: " + tc.getAcTimeMs() + "ms"
            + (hasChecker ? " [checker]" : " [string-compare]");
        if (issues.isEmpty()) {
            tc.setStatus(Testcase.ValidationStatus.VALID);
            String notes = String.join(" | ", skipNotes);
            tc.setValidationMessage(notes.isBlank()
                ? "All checks passed. " + acNote
                : acNote + " | " + notes);
        } else {
            tc.setStatus(Testcase.ValidationStatus.INVALID);
            String notes = String.join(" | ", skipNotes);
            String issueStr = String.join("; ", issues);
            tc.setValidationMessage(notes.isBlank() ? issueStr : issueStr + " | " + notes);
        }
    }

    private String normalizeOutput(String output) {
        if (output == null) return "";
        return output.trim()
                     .replaceAll("\\r\\n", "\n")      // Windows CRLF → LF (must be first)
                     .replaceAll("\\r", "\n")          // old Mac CR → LF
                     .replaceAll("[ \t]+\n", "\n")     // trailing spaces/tabs per line
                     .replaceAll("\n+$", "");           // trailing blank lines at end
        // NOTE: do NOT collapse inline spaces — "1 2 3" and "1  2  3" are different outputs.
    }

    // =========================================================================
    //  FILE I/O
    // =========================================================================

    private String saveTestFile(int index, String ext, String content) throws IOException {
        String filename = String.format("test%03d.%s", index + 1, ext);
        Path path = Paths.get(testcaseDir, filename);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
    }

    private void clearTestcaseDir() {
        File dir = new File(testcaseDir);
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    f.delete();
                }
            }
        }
    }

    private void ensureDir(String path) {
        try { Files.createDirectories(Paths.get(path)); }
        catch (IOException e) { System.err.println("Cannot create dir: " + path); }
    }

    public List<Testcase> getTestcases() {
        return Collections.unmodifiableList(testcases);
    }

    public String getTestcaseDir() { return testcaseDir; }

    // =========================================================================
    //  INNER: Compile Report
    // =========================================================================

    public static class CompileReport {
        public ExecutionResult generatorResult;
        public ExecutionResult checkerResult;
        public ExecutionResult acResult;
        public ExecutionResult waResult;
        public ExecutionResult tleResult;

        public boolean allRequiredSucceeded(boolean needChecker) {
            boolean genOk = generatorResult != null && generatorResult.isSuccess();
            boolean acOk  = acResult != null && acResult.isSuccess();
            if (needChecker) {
                boolean chkOk = checkerResult != null && checkerResult.isSuccess();
                return genOk && acOk && chkOk;
            }
            return genOk && acOk;
        }

        public String getSummary() {
            StringBuilder sb = new StringBuilder();
            appendStatus(sb, "Generator",  generatorResult);
            appendStatus(sb, "Checker",    checkerResult);
            appendStatus(sb, "AC Solution", acResult);
            appendStatus(sb, "WA Solution", waResult);
            appendStatus(sb, "TLE Solution", tleResult);
            return sb.toString();
        }

        private void appendStatus(StringBuilder sb, String name, ExecutionResult r) {
            if (r == null) {
                sb.append("  ").append(name).append(": [skipped]\n");
            } else if (r.isSuccess()) {
                sb.append("  [OK] ").append(name).append(": Compiled OK (").append(r.getExecutionTimeMs()).append("ms)\n");
            } else {
                sb.append("  [FAIL] ").append(name).append(": FAILED\n");
                if (!r.getStderr().isBlank()) {
                    sb.append("    ").append(r.getStderr().trim().replace("\n", "\n    ")).append("\n");
                }
            }
        }
    }
}
