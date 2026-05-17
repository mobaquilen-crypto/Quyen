package model;

/**
 * Model representing a source code snippet with its type and language
 */
public class SourceCode {

    public enum Type {
        GENERATOR("Generator"),
        CHECKER("Checker"),
        AC_SOLUTION("AC Solution"),
        WA_SOLUTION("WA Solution"),
        TLE_SOLUTION("TLE Solution");

        private final String displayName;
        Type(String displayName) { this.displayName = displayName; }
        public String getDisplayName() { return displayName; }
    }

    public enum Language {
        CPP("C++", "cpp", "g++", new String[]{"g++", "-O2", "-o"}),
        JAVA("Java", "java", "javac", new String[]{"javac"}),
        PYTHON("Python", "py", "python3", new String[]{});

        private final String displayName;
        private final String extension;
        private final String compiler;
        private final String[] compileArgs;

        Language(String displayName, String extension, String compiler, String[] compileArgs) {
            this.displayName = displayName;
            this.extension = extension;
            this.compiler = compiler;
            this.compileArgs = compileArgs;
        }

        public String getDisplayName() { return displayName; }
        public String getExtension() { return extension; }
        public String getCompiler() { return compiler; }
        public String[] getCompileArgs() { return compileArgs; }
    }

    private Type type;
    private Language language;
    private String code;
    private String compiledPath;  // path to compiled binary
    private boolean compiled;

    public SourceCode(Type type, Language language) {
        this.type = type;
        this.language = language;
        this.code = "";
        this.compiled = false;
    }

    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }

    public Language getLanguage() { return language; }
    public void setLanguage(Language language) { this.language = language; }

    public String getCode() { return code; }
    public void setCode(String code) {
        this.code = code;
        this.compiled = false; // reset compiled state when code changes
    }

    public String getCompiledPath() { return compiledPath; }
    public void setCompiledPath(String compiledPath) { this.compiledPath = compiledPath; }

    public boolean isCompiled() { return compiled; }
    public void setCompiled(boolean compiled) { this.compiled = compiled; }

    @Override
    public String toString() {
        return type.getDisplayName() + " [" + language.getDisplayName() + "]";
    }
}
