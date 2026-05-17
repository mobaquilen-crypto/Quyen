package dao;

import model.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Data Access Layer — handles file I/O for source code, project metadata, and testcase export.
 * Testcase files themselves are managed by TestcaseManager (in workspace/testcases/).
 */
public class FileDAO {

    private final String projectRoot;

    public FileDAO(String projectRoot) {
        this.projectRoot = projectRoot;
        ensureDirectories();
    }

    private void ensureDirectories() {
        try {
            Files.createDirectories(Paths.get(projectRoot));
            Files.createDirectories(Paths.get(projectRoot, "sources"));
            Files.createDirectories(Paths.get(projectRoot, "workspace", "src"));
            Files.createDirectories(Paths.get(projectRoot, "workspace", "bin"));
        } catch (IOException e) {
            System.err.println("[DAO] Cannot create project directories: " + e.getMessage());
        }
    }

    // =========================================================================
    //  SOURCE CODE FILES
    // =========================================================================

    public void saveSourceCode(SourceCode source, String name) throws IOException {
        String ext = source.getLanguage().getExtension();
        Path path = Paths.get(projectRoot, "sources", name + "." + ext);
        Files.writeString(path, source.getCode(), StandardCharsets.UTF_8);
        System.out.println("[DAO] Saved source: " + path);
    }

    // =========================================================================
    //  PROJECT METADATA
    // =========================================================================

    public void saveProjectMeta(Problem problem) throws IOException {
        Properties props = new Properties();
        props.setProperty("title",       problem.getTitle() != null ? problem.getTitle() : "");
        props.setProperty("timeLimit",   String.valueOf(problem.getTimeLimit()));
        props.setProperty("memoryLimit", String.valueOf(problem.getMemoryLimit()));
        props.setProperty("description", problem.getDescription() != null ? problem.getDescription() : "");

        Path path = Paths.get(projectRoot, "problem.properties");
        try (OutputStream os = Files.newOutputStream(path)) {
            props.store(os, "Contest Testing System - Problem Metadata");
        }
    }

    public Problem loadProjectMeta() throws IOException {
        Path path = Paths.get(projectRoot, "problem.properties");
        Problem problem = new Problem();
        if (!Files.exists(path)) return problem;

        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(path)) {
            props.load(is);
        }
        problem.setTitle(props.getProperty("title", ""));
        problem.setTimeLimit(Integer.parseInt(props.getProperty("timeLimit", "1")));
        problem.setMemoryLimit(Integer.parseInt(props.getProperty("memoryLimit", "256")));
        problem.setDescription(props.getProperty("description", ""));
        return problem;
    }

    // =========================================================================
    //  EXPORT
    // =========================================================================

    /**
     * Export all testcases from a source directory (workspace/testcases) to a target directory.
     * Called by AppController.exportTestcases() with the correct workspace path.
     */
    public int exportTestcasesFrom(String sourceDir, String targetDir) throws IOException {
        Files.createDirectories(Paths.get(targetDir));
        File srcDir = new File(sourceDir);
        if (!srcDir.exists()) return 0;

        File[] files = srcDir.listFiles();
        if (files == null) return 0;

        int count = 0;
        for (File f : files) {
            if (f.isFile()) {
                Files.copy(f.toPath(), Paths.get(targetDir, f.getName()),
                    StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        return count;
    }

    // =========================================================================
    //  GETTERS
    // =========================================================================

    public String getProjectRoot() { return projectRoot; }
    public String getWorkspaceDir() { return Paths.get(projectRoot, "workspace").toString(); }
}
