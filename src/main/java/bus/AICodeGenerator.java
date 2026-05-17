package bus;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import model.SourceCode;

/**
 * AI Code Generator — calls Groq API (Llama 3.3 70B) to generate
 * AC / WA / TLE / Generator / Checker code for a given problem.
 */
public class AICodeGenerator {

    private static final String API_KEY = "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";
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL   = "llama-3.3-70b-versatile";

    private static AICodeGenerator instance;

    private AICodeGenerator() {}

    public static synchronized AICodeGenerator getInstance() {
        if (instance == null) instance = new AICodeGenerator();
        return instance;
    }

    public String getApiKey() { return API_KEY; }
    /** API key is hardcoded — this method is a no-op stub for future configurability. */
    public void setApiKey(String key) {}
    public boolean hasApiKey() { return true; }

    // =========================================================================
    //  Public API
    // =========================================================================

    private static final int WA_MAX_RETRIES = 4;

    public String generate(String problemDescription, SourceCode.Type type,
                           String language) throws Exception {
        if (type == SourceCode.Type.WA_SOLUTION) {
            return generateWAWithRetry(problemDescription, language);
        }
        String systemPrompt = buildSystemPrompt(type, language);
        String userPrompt   = buildUserPrompt(problemDescription, type, language);
        return callGroq(systemPrompt, userPrompt);
    }

    // =========================================================================
    //  WA Generation with compile+run verify
    // =========================================================================

    /**
     * Sinh WA solution với verify thực sự:
     * 1. Gọi AI sinh AC solution nhanh (dùng làm oracle)
     * 2. Gọi AI sinh WA với hint cụ thể
     * 3. Compile cả 2, chạy trên vài input ngẫu nhiên nhỏ
     * 4. Nếu WA ra đúng hết → thử hint tiếp theo (tối đa WA_MAX_RETRIES lần)
     */
    private String generateWAWithRetry(String problemDescription, String language) throws Exception {
        // Chỉ verify được C++ — ngôn ngữ khác trả về thẳng
        if (!"C++".equals(language)) {
            return callGroq(
                buildSystemPrompt(SourceCode.Type.WA_SOLUTION, language),
                buildUserPrompt(problemDescription, SourceCode.Type.WA_SOLUTION, language)
            );
        }

        // Bước 1: sinh AC làm oracle để verify
        System.out.println("[AICodeGenerator] Generating AC oracle for WA verification...");
        String acCode = callGroq(
            buildSystemPrompt(SourceCode.Type.AC_SOLUTION, language),
            buildUserPrompt(problemDescription, SourceCode.Type.AC_SOLUTION, language)
        );

        // Bước 2: sinh Generator nhỏ để tạo input verify
        System.out.println("[AICodeGenerator] Generating mini-generator for WA verification...");
        String genCode = callGroq(
            buildSystemPrompt(SourceCode.Type.GENERATOR, language),
            buildUserPrompt(problemDescription, SourceCode.Type.GENERATOR, language)
                + "\n\nIMPORTANT: Generate SMALL inputs (N <= 20) for quick testing. Use the seed from argv[1]."
        );

        // Bước 3: compile AC + Generator vào temp dir
        Path tmpDir = Files.createTempDirectory("wa_verify_");
        try {
            String acBin  = compileCppTemp(tmpDir, "ac",  acCode);
            String genBin = compileCppTemp(tmpDir, "gen", genCode);

            if (acBin == null || genBin == null) {
                System.out.println("[AICodeGenerator] Cannot compile AC/Generator oracle — skipping verify.");
                return generateWANoVerify(problemDescription, language, 0);
            }

            // Bước 4: thử từng hint, verify từng cái
            String[] bugHints = {
                "Use int instead of long long throughout the ENTIRE solution — every variable, every array, every computation. This causes arithmetic overflow when values are large (near 10^9), giving wrong answers on most inputs.",
                "Use a divide-and-conquer approach: split array at midpoint, recursively find max subarray in left half and right half, return the maximum. COMPLETELY SKIP the cross-midpoint case. This fails whenever the optimal subarray spans the middle.",
                "Use prefix sums: compute prefix[i] = A[0]+...+A[i]. Then answer = max over all j>i of (prefix[j] - prefix[i]). BUT use wrong index: prefix[j] - prefix[i+1] instead of prefix[j] - prefix[i]. This off-by-one causes wrong answer on most inputs.",
                "Use a greedy approach: iterate and maintain current sum, but RESET to current element (not 0) every time current sum drops below the AVERAGE of elements seen so far. This heuristic is wrong on most inputs.",
            };

            for (int attempt = 0; attempt < WA_MAX_RETRIES; attempt++) {
                String hint = bugHints[attempt % bugHints.length];
                System.out.println("[AICodeGenerator] WA attempt " + (attempt+1) + "/" + WA_MAX_RETRIES);

                String waCode = callGroq(
                    buildSystemPrompt(SourceCode.Type.WA_SOLUTION, language),
                    buildUserPrompt(problemDescription, SourceCode.Type.WA_SOLUTION, language)
                        + "\n\nMANDATORY BUG STRATEGY — implement EXACTLY this and nothing else:\n" + hint
                        + "\n\nDo NOT fix the bug. The solution MUST produce wrong output on typical inputs."
                );

                String waBin = compileCppTemp(tmpDir, "wa_attempt" + attempt, waCode);
                if (waBin == null) {
                    System.out.println("[AICodeGenerator] WA attempt " + (attempt+1) + " compile failed — retrying.");
                    continue;
                }

                if (verifyWAIsBad(genBin, acBin, waBin, tmpDir)) {
                    System.out.println("[AICodeGenerator] WA attempt " + (attempt+1) + " verified BAD. Using it.");
                    return waCode;
                }
                System.out.println("[AICodeGenerator] WA attempt " + (attempt+1) + " still correct — retrying.");
            }

            System.out.println("[AICodeGenerator] All retries exhausted. Forcing int-overflow WA.");
            return generateWANoVerify(problemDescription, language, 0);

        } finally {
            deleteDir(tmpDir.toFile());
        }
    }

    /**
     * Sinh WA không verify — dùng khi không compile được oracle.
     */
    private String generateWANoVerify(String problemDescription, String language, int hintIndex) throws Exception {
        String[] fallbackHints = {
            "Use int instead of long long throughout the ENTIRE solution to cause overflow.",
            "Use divide-and-conquer but skip the cross-midpoint subarray.",
        };
        String hint = fallbackHints[hintIndex % fallbackHints.length];
        return callGroq(
            buildSystemPrompt(SourceCode.Type.WA_SOLUTION, language),
            buildUserPrompt(problemDescription, SourceCode.Type.WA_SOLUTION, language)
                + "\n\nMANDATORY: " + hint
        );
    }

    /**
     * Chạy Generator tạo input → AC lấy expected → WA lấy actual.
     * Trả về true nếu WA sai ít nhất 1 trong NUM_VERIFY_CASES input.
     */
    private boolean verifyWAIsBad(String genBin, String acBin, String waBin, Path tmpDir) {
        int NUM_VERIFY_CASES = 8;
        int badCount = 0;

        for (int seed = 1; seed <= NUM_VERIFY_CASES; seed++) {
            try {
                // Chạy generator với seed
                String input = runProcess(new String[]{genBin, String.valueOf(seed)}, "", 5);
                if (input == null || input.isBlank()) continue;

                // Chạy AC → expected
                String expected = runProcess(new String[]{acBin}, input, 10);
                if (expected == null) continue;
                expected = expected.trim();

                // Chạy WA → actual
                String actual = runProcess(new String[]{waBin}, input, 10);
                if (actual == null) continue;
                actual = actual.trim();

                if (!actual.equals(expected)) {
                    badCount++;
                    System.out.println("[AICodeGenerator] WA bad on seed=" + seed
                        + " expected=" + expected + " got=" + actual);
                    if (badCount >= 2) return true; // đủ 2 case sai → chắc chắn WA
                }
            } catch (Exception e) {
                // ignore individual test errors
            }
        }

        return badCount >= 1; // ít nhất 1 case sai là đủ
    }

    // =========================================================================
    //  Compile & Run helpers
    // =========================================================================

    /**
     * Compile một file C++ vào tmpDir, trả về đường dẫn binary (hoặc null nếu lỗi).
     */
    private String compileCppTemp(Path tmpDir, String name, String code) {
        try {
            Path src = tmpDir.resolve(name + ".cpp");
            Path bin = tmpDir.resolve(name + (isWindows() ? ".exe" : ""));
            Files.writeString(src, code, StandardCharsets.UTF_8);

            ProcessBuilder pb = new ProcessBuilder(
                "g++", "-O2", "-std=c++17", "-o", bin.toString(), src.toString()
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            String compileLog = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            boolean ok = p.waitFor(20, TimeUnit.SECONDS);
            if (!ok || p.exitValue() != 0) {
                System.out.println("[AICodeGenerator] Compile failed for " + name + ": " + compileLog.substring(0, Math.min(200, compileLog.length())));
                return null;
            }
            return bin.toString();
        } catch (Exception e) {
            System.out.println("[AICodeGenerator] compileCppTemp error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Chạy một process với stdin, trả về stdout (hoặc null nếu timeout/error).
     */
    private String runProcess(String[] cmd, String stdin, int timeoutSec) {
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            Process p = pb.start();

            // Feed stdin
            try (OutputStream os = p.getOutputStream()) {
                if (stdin != null && !stdin.isBlank()) {
                    os.write(stdin.getBytes(StandardCharsets.UTF_8));
                }
            }

            boolean finished = p.waitFor(timeoutSec, TimeUnit.SECONDS);
            if (!finished) {
                p.destroyForcibly();
                return null;
            }

            return new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }

    private void deleteDir(File dir) {
        if (dir == null || !dir.exists()) return;
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) f.delete();
        dir.delete();
    }

    private boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    // =========================================================================
    //  Prompt builders
    // =========================================================================

    private String buildSystemPrompt(SourceCode.Type type, String language) {
        String base = "You are an expert competitive programmer. Generate " + language + " code. "
                    + "Return ONLY the raw source code — no markdown fences, no explanation, no extra text.\n\n";

        return switch (type) {
            case AC_SOLUTION -> base
                + "Generate a CORRECT and EFFICIENT solution (AC). "
                + "Use optimal algorithm. For C++: use fast I/O (ios_base::sync_with_stdio(false); cin.tie(NULL)), "
                + "include all necessary headers, and ensure the solution handles ALL edge cases correctly. "
                + "The code must compile with: g++ -O2 -std=c++17 -Wall";

            case WA_SOLUTION -> base
                + "Generate an INTENTIONALLY WRONG solution (WA). "
                + "CRITICAL REQUIREMENTS:\n"
                + "1. The code MUST compile and run without crashes or runtime errors.\n"
                + "2. The bug MUST produce WRONG output on the MAJORITY of large random test cases with MIXED positive and negative numbers.\n"
                + "3. The wrong answer must differ from the correct answer on typical inputs — not just all-negative or all-positive corner cases.\n"
                + "4. Choose ONE of these proven bug strategies:\n"
                + "   (a) Use int instead of long long → causes overflow when values are near 10^9.\n"
                + "   (b) Wrong DP/greedy transition that gives wrong result on most random arrays.\n"
                + "   (c) Off-by-one in loop bounds that skips or double-counts elements in most cases.\n"
                + "5. DO NOT use: bugs only triggered by all-negative input, empty arrays, or N=1.\n"
                + "6. Add comment: // BUG: <which strategy and why it fails on most inputs>.";

            case TLE_SOLUTION -> base
                + "Generate a CORRECT but VERY SLOW solution (TLE). "
                + "Use naive brute-force O(n^2) or worse. The output must be CORRECT (same as AC solution). "
                + "Add a comment // TIME COMPLEXITY: <big-O>. "
                + "The code must compile and run — just slowly.";

            case GENERATOR -> base
                + "Generate a random test case GENERATOR. "
                + "REQUIREMENTS:\n"
                + "1. Accept one integer argument: seed (argv[1] for C++, args[0] for Java/Python).\n"
                + "2. Use mt19937 seeded with that seed for C++.\n"
                + "3. Output valid input strictly matching the problem constraints to stdout.\n"
                + "4. Generate LARGE test sizes (at least 70% of max constraint) to stress-test solutions.\n"
                + "5. Mix scenarios: use seed%3==0 for all-negative values, seed%3==1 for all-positive, seed%3==2 for mixed — to cover all edge cases.\n"
                + "6. Do NOT hardcode a fixed N — vary it based on the seed.";

            case CHECKER -> base
                + "Generate a CHECKER program in C++. \n"
                + "STRICT REQUIREMENTS:\n"
                + "1. main() accepts 3 arguments: argv[1]=input_file, argv[2]=expected_output_file, argv[3]=actual_output_file.\n"
                + "2. Read argv[2] (expected) and argv[3] (actual) line by line, trim trailing whitespace, compare.\n"
                + "3. argv[1] (input) is available if the checker needs problem-specific context to judge.\n"
                + "4. Print 'AC' and exit(0) if outputs match, print 'WA' and exit(1) if they differ.\n"
                + "5. Use only standard C++ headers: <iostream> <fstream> <string> <sstream> <algorithm>.\n"
                + "6. Must compile cleanly with: g++ -O2 -std=c++17 -Wall\n"
                + "7. Do NOT use: filesystem, regex, or any C++20 features.\n"
                + "Example structure:\n"
                + "#include<fstream>\n#include<string>\n#include<iostream>\n"
                + "int main(int argc,char**argv){\n"
                + "  std::ifstream fe(argv[2]),fa(argv[3]);\n"
                + "  std::string le,la;\n"
                + "  bool ok=true;\n"
                + "  while(std::getline(fe,le)){\n"
                + "    if(!std::getline(fa,la)){ok=false;break;}\n"
                + "    while(!le.empty()&&(le.back()==' '||le.back()=='\\r'))le.pop_back();\n"
                + "    while(!la.empty()&&(la.back()==' '||la.back()=='\\r'))la.pop_back();\n"
                + "    if(le!=la){ok=false;break;}\n"
                + "  }\n"
                + "  if(ok&&std::getline(fa,la))ok=false;\n"
                + "  std::cout<<(ok?\"AC\":\"WA\")<<std::endl;\n"
                + "  return ok?0:1;\n"
                + "}";
        };
    }

    private String buildUserPrompt(String problemDescription, SourceCode.Type type, String language) {
        return "Problem:\n---\n" + problemDescription + "\n---\n\nGenerate the "
             + type.getDisplayName() + " in " + language + ".";
    }

    // =========================================================================
    //  HTTP call to Groq API (OpenAI-compatible)
    // =========================================================================

    private String callGroq(String systemPrompt, String userPrompt) throws Exception {
        String body = "{"
            + "\"model\":\"" + MODEL + "\","
            + "\"max_tokens\":2048,"
            + "\"temperature\":0.2,"
            + "\"messages\":["
            + "{\"role\":\"system\",\"content\":" + jsonQuote(systemPrompt) + "},"
            + "{\"role\":\"user\",\"content\":" + jsonQuote(userPrompt) + "}"
            + "]}";

        HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(API_URL))
            .timeout(Duration.ofSeconds(120))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + API_KEY)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("Groq API error " + response.statusCode() + ": " + response.body());
        }

        return parseGroqResponse(response.body());
    }

    private String parseGroqResponse(String json) {
        int choicesIdx = json.indexOf("\"choices\"");
        if (choicesIdx < 0) choicesIdx = 0;
        int idx = json.indexOf("\"content\":", choicesIdx);
        if (idx < 0) throw new RuntimeException("Unexpected Groq response: " + json);

        int start = json.indexOf("\"", idx + 10) + 1;
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(i + 1);
                switch (next) {
                    case 'n'  -> { sb.append('\n'); i++; }
                    case 't'  -> { sb.append('\t'); i++; }
                    case 'r'  -> { sb.append('\r'); i++; }
                    case '"'  -> { sb.append('"');  i++; }
                    case '\\' -> { sb.append('\\'); i++; }
                    case 'u'  -> {
                        if (i + 5 < json.length()) {
                            String hex = json.substring(i + 2, i + 6);
                            try { sb.append((char) Integer.parseInt(hex, 16)); i += 5; }
                            catch (NumberFormatException ex) { sb.append(c); }
                        } else { sb.append(c); }
                    }
                    default -> sb.append(c);
                }
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }

        String code = sb.toString().trim();
        if (code.startsWith("```")) {
            int firstNewline = code.indexOf('\n');
            if (firstNewline >= 0) code = code.substring(firstNewline + 1);
            if (code.endsWith("```")) code = code.substring(0, code.lastIndexOf("```")).trim();
        }
        return code;
    }

    private String jsonQuote(String s) {
        return "\"" + s.replace("\\", "\\\\")
                       .replace("\"", "\\\"")
                       .replace("\n", "\\n")
                       .replace("\r", "\\r")
                       .replace("\t", "\\t") + "\"";
    }
}
