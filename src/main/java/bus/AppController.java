package bus;

import dao.FileDAO;
import model.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;

/**
 * Application Controller - bridges GUI ↔ BUS ↔ DAO
 * Singleton to hold shared state across panels
 */
public class AppController {

    private static AppController instance;

    private final FileDAO fileDAO;
    private final ExecutionEngine executionEngine;
    private final TestcaseManager testcaseManager;
    private final OCRService ocrService;

    // Current project state
    private Problem currentProblem;
    private SourceCode generatorSource;
    private SourceCode checkerSource;
    private SourceCode acSource;
    private SourceCode waSource;
    private SourceCode tleSource;

    private String defaultProjectRoot;

    private AppController() {
        // Default project directory in user home
        defaultProjectRoot = Paths.get(System.getProperty("user.home"),
            "ContestTestingSystem", "default_project").toString();

        fileDAO = new FileDAO(defaultProjectRoot);
        executionEngine = new ExecutionEngine(fileDAO.getWorkspaceDir());
        testcaseManager = new TestcaseManager(executionEngine);
        ocrService = new OCRService();

        currentProblem = new Problem();

        // Init source codes with empty content
        generatorSource = new SourceCode(SourceCode.Type.GENERATOR, SourceCode.Language.CPP);
        checkerSource   = new SourceCode(SourceCode.Type.CHECKER,   SourceCode.Language.CPP);
        acSource        = new SourceCode(SourceCode.Type.AC_SOLUTION, SourceCode.Language.CPP);
        waSource        = new SourceCode(SourceCode.Type.WA_SOLUTION, SourceCode.Language.CPP);
        tleSource       = new SourceCode(SourceCode.Type.TLE_SOLUTION, SourceCode.Language.CPP);
    }

    public static synchronized AppController getInstance() {
        if (instance == null) {
            instance = new AppController();
        }
        return instance;
    }

    // =========================================================================
    //  OCR
    // =========================================================================

    public String extractTextFromImage(String imagePath) {
        return ocrService.extractTextFromImage(imagePath);
    }

    public boolean isOCRAvailable() {
        return ocrService.isAvailable();
    }

    // =========================================================================
    //  COMPILE ALL
    // =========================================================================

    public TestcaseManager.CompileReport compileAll() {
        // Sync source content before compiling
        return testcaseManager.compileAll(
            generatorSource.getCode().isBlank() ? null : generatorSource,
            checkerSource.getCode().isBlank()   ? null : checkerSource,
            acSource.getCode().isBlank()         ? null : acSource,
            waSource.getCode().isBlank()         ? null : waSource,
            tleSource.getCode().isBlank()         ? null : tleSource
        );
    }

    // =========================================================================
    //  GENERATE & VALIDATE
    // =========================================================================

    public void generateAndValidate(int count, int startSeed,
                                     TestcaseManager.ProgressListener listener) {
        int timeLimit = currentProblem.getTimeLimit();
        testcaseManager.generateAndValidate(count, startSeed, timeLimit, listener);
    }

    // =========================================================================
    //  PROJECT PERSISTENCE
    // =========================================================================

    public void saveProject() throws IOException {
        fileDAO.saveProjectMeta(currentProblem);
        if (!generatorSource.getCode().isBlank())
            fileDAO.saveSourceCode(generatorSource, "generator");
        if (!checkerSource.getCode().isBlank())
            fileDAO.saveSourceCode(checkerSource, "checker");
        if (!acSource.getCode().isBlank())
            fileDAO.saveSourceCode(acSource, "ac_solution");
        if (!waSource.getCode().isBlank())
            fileDAO.saveSourceCode(waSource, "wa_solution");
        if (!tleSource.getCode().isBlank())
            fileDAO.saveSourceCode(tleSource, "tle_solution");
    }

    public void loadProject() throws IOException {
        currentProblem = fileDAO.loadProjectMeta();
    }

    public int exportTestcases(String targetDir) throws IOException {
        // Testcase files are stored in TestcaseManager's directory (workspace/testcases),
        // not in FileDAO's projectRoot/testcases — must use the correct source path.
        return fileDAO.exportTestcasesFrom(testcaseManager.getTestcaseDir(), targetDir);
    }

    // =========================================================================
    //  GETTERS / SETTERS
    // =========================================================================

    public Problem getCurrentProblem() { return currentProblem; }
    public void setCurrentProblem(Problem p) { this.currentProblem = p; }

    public SourceCode getGeneratorSource() { return generatorSource; }
    public SourceCode getCheckerSource()   { return checkerSource; }
    public SourceCode getAcSource()        { return acSource; }
    public SourceCode getWaSource()        { return waSource; }
    public SourceCode getTleSource()       { return tleSource; }

    public FileDAO getFileDAO()                   { return fileDAO; }
    public ExecutionEngine getExecutionEngine()    { return executionEngine; }
    public TestcaseManager getTestcaseManager()    { return testcaseManager; }
    public OCRService getOcrService()              { return ocrService; }

    public String getProjectRoot() { return defaultProjectRoot; }

    public void shutdown() {
        executionEngine.shutdown();
    }
}
