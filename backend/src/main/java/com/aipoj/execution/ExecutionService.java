package com.aipoj.execution;

import com.aipoj.problem.TestCase;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Code Execution Engine.
 *
 * Compiles and runs user-submitted code against test cases using
 * isolated OS processes. For production, each run should be inside
 * a Docker sandbox container (see DockerSandboxRunner for the
 * production implementation). This class provides a ProcessBuilder-
 * based approach suitable for development and demonstration.
 *
 * Supported languages: JAVA | PYTHON | CPP
 */
@Slf4j
@Service
public class ExecutionService {

    @Value("${execution.sandbox.memory-limit-mb:256}")
    private int memoryLimitMb;

    private static final String TEMP_DIR = System.getProperty("java.io.tmpdir") + "/aipoj-sandbox/";

    /**
     * Run source code against all provided test cases.
     * Returns the first non-ACCEPTED verdict, or ACCEPTED if all pass.
     */
    public ExecutionResult execute(String sourceCode, String language,
                                   List<TestCase> testCases, int timeLimitMs) {
        Path workDir = createWorkDir();
        try {
            // 1. Write source file
            Path sourceFile = writeSourceFile(workDir, sourceCode, language);

            // 2. Compile (if needed)
            if (!language.equalsIgnoreCase("PYTHON")) {
                ExecutionResult compileResult = compile(workDir, sourceFile, language, timeLimitMs);
                if (compileResult.getVerdict() == Verdict.COMPILATION_ERROR) {
                    return compileResult;
                }
            }

            // 3. Run against each test case
            int passed = 0;
            for (TestCase tc : testCases) {
                ExecutionResult result = runSingle(workDir, language, tc.getInput(),
                        tc.getExpectedOutput(), timeLimitMs);
                if (result.getVerdict() != Verdict.ACCEPTED) {
                    return ExecutionResult.builder()
                            .verdict(result.getVerdict())
                            .errorMessage(result.getErrorMessage())
                            .runtimeMs(result.getRuntimeMs())
                            .memoryKb(result.getMemoryKb())
                            .build();
                }
                passed++;
            }

            return ExecutionResult.builder()
                    .verdict(Verdict.ACCEPTED)
                    .runtimeMs(0)
                    .memoryKb(0)
                    .build();

        } catch (Exception e) {
            log.error("Execution engine error", e);
            return ExecutionResult.builder()
                    .verdict(Verdict.RUNTIME_ERROR)
                    .errorMessage("Internal execution error: " + e.getMessage())
                    .build();
        } finally {
            deleteWorkDir(workDir);
        }
    }

    // ─── Private helpers ─────────────────────────────────────────

    private Path writeSourceFile(Path workDir, String code, String language) throws IOException {
        String filename = switch (language.toUpperCase()) {
            case "JAVA"   -> "Solution.java";
            case "CPP"    -> "solution.cpp";
            case "PYTHON" -> "solution.py";
            default -> throw new IllegalArgumentException("Unsupported language: " + language);
        };
        Path file = workDir.resolve(filename);
        Files.writeString(file, code);
        return file;
    }

    private ExecutionResult compile(Path workDir, Path sourceFile, String language, int timeLimitMs)
            throws IOException, InterruptedException {
        ProcessBuilder pb = switch (language.toUpperCase()) {
            case "JAVA" -> new ProcessBuilder("javac", sourceFile.toString())
                    .directory(workDir.toFile()).redirectErrorStream(true);
            case "CPP"  -> new ProcessBuilder("g++", "-O2", "-o", "solution",
                    sourceFile.toString())
                    .directory(workDir.toFile()).redirectErrorStream(true);
            default -> throw new IllegalArgumentException("Compile not needed for: " + language);
        };

        Process process = pb.start();
        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return ExecutionResult.builder().verdict(Verdict.COMPILATION_ERROR)
                    .errorMessage("Compilation timed out").build();
        }

        if (process.exitValue() != 0) {
            String error = new String(process.getInputStream().readAllBytes());
            return ExecutionResult.builder().verdict(Verdict.COMPILATION_ERROR)
                    .errorMessage(error).build();
        }

        return ExecutionResult.builder().verdict(Verdict.ACCEPTED).build();
    }

    private ExecutionResult runSingle(Path workDir, String language,
                                       String input, String expectedOutput,
                                       int timeLimitMs) throws IOException, InterruptedException {

        ProcessBuilder pb = switch (language.toUpperCase()) {
            case "JAVA"   -> new ProcessBuilder("java", "-Xmx" + memoryLimitMb + "m", "Solution")
                    .directory(workDir.toFile());
            case "CPP"    -> new ProcessBuilder(workDir.resolve("solution").toString())
                    .directory(workDir.toFile());
            case "PYTHON" -> new ProcessBuilder("python3", "solution.py")
                    .directory(workDir.toFile());
            default -> throw new IllegalArgumentException("Unsupported language: " + language);
        };
        pb.redirectErrorStream(false);

        long start   = System.currentTimeMillis();
        Process proc = pb.start();

        // Write stdin
        try (OutputStream os = proc.getOutputStream()) {
            os.write(input.getBytes());
        }

        boolean finished = proc.waitFor(timeLimitMs + 2000L, TimeUnit.MILLISECONDS);
        long elapsed = System.currentTimeMillis() - start;

        if (!finished) {
            proc.destroyForcibly();
            return ExecutionResult.builder()
                    .verdict(Verdict.TIME_LIMIT_EXCEEDED)
                    .runtimeMs((int) elapsed).build();
        }

        if (elapsed > timeLimitMs) {
            return ExecutionResult.builder()
                    .verdict(Verdict.TIME_LIMIT_EXCEEDED)
                    .runtimeMs((int) elapsed).build();
        }

        String stdout = new String(proc.getInputStream().readAllBytes()).trim();
        String stderr = new String(proc.getErrorStream().readAllBytes()).trim();

        if (proc.exitValue() != 0) {
            return ExecutionResult.builder()
                    .verdict(Verdict.RUNTIME_ERROR)
                    .errorMessage(stderr)
                    .runtimeMs((int) elapsed).build();
        }

        if (!stdout.equals(expectedOutput.trim())) {
            return ExecutionResult.builder()
                    .verdict(Verdict.WRONG_ANSWER)
                    .actualOutput(stdout)
                    .runtimeMs((int) elapsed).build();
        }

        return ExecutionResult.builder()
                .verdict(Verdict.ACCEPTED)
                .runtimeMs((int) elapsed).build();
    }

    private Path createWorkDir() {
        try {
            Path dir = Paths.get(TEMP_DIR + UUID.randomUUID());
            Files.createDirectories(dir);
            return dir;
        } catch (IOException e) {
            throw new RuntimeException("Failed to create sandbox work directory", e);
        }
    }

    private void deleteWorkDir(Path workDir) {
        try {
            if (Files.exists(workDir)) {
                Files.walk(workDir)
                        .sorted((a, b) -> -a.compareTo(b))
                        .forEach(p -> {
                            try { Files.deleteIfExists(p); }
                            catch (IOException ignored) {}
                        });
            }
        } catch (IOException e) {
            log.warn("Failed to clean up sandbox dir: {}", workDir, e);
        }
    }
}

