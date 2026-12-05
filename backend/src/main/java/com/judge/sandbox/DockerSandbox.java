package com.judge.sandbox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Compiles and runs untrusted Java inside short-lived, locked-down containers. */
public class DockerSandbox implements AutoCloseable {
    public static final String IMAGE = "eclipse-temurin:17-jdk";
    private static final long MAX_OUTPUT = 1_000_000;

    public record Result(int exitCode, String output, String error, boolean tooMuchOutput, long millis) {}

    private final Path dir;

    public DockerSandbox(String code) throws IOException {
        dir = Files.createTempDirectory("judge-");
        Files.createDirectory(dir.resolve("code"));
        Files.writeString(dir.resolve("code/Main.java"), code);
        // the container runs as an unprivileged user, so it needs access to this folder only
        Files.setPosixFilePermissions(dir.resolve("code"), PosixFilePermissions.fromString("rwxrwxrwx"));
        Files.setPosixFilePermissions(dir.resolve("code/Main.java"), PosixFilePermissions.fromString("rw-r--r--"));
        Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwxr-xr-x"));
    }

    public Result compile() throws IOException, InterruptedException {
        return docker("", 30, "rw", 512, "timeout", "20", "javac", "-J-Xmx256m", "-d", "/code", "/code/Main.java");
    }

    public Result run(String input, int timeLimitMs, int memoryMb) throws IOException, InterruptedException {
        String seconds = String.valueOf(timeLimitMs / 1000.0);
        return docker(input, timeLimitMs / 1000 + 15, "ro", memoryMb,
                "timeout", "-k", "1", seconds, "java", "-Xmx" + (memoryMb * 3 / 4) + "m", "-cp", "/code", "Main");
    }

    private Result docker(String input, int hardLimitSec, String mode, int memoryMb, String... command)
            throws IOException, InterruptedException {
        String name = "judge-" + UUID.randomUUID();
        Path in = Files.writeString(dir.resolve("in.txt"), input + "\n");
        Path out = dir.resolve("out.txt"), err = dir.resolve("err.txt");
        List<String> args = new ArrayList<>(List.of("docker", "run", "--rm", "-i", "--name", name,
                "--network", "none", "--memory", memoryMb + "m", "--memory-swap", memoryMb + "m",
                "--cpus", "1", "--pids-limit", "64", "--read-only", "--tmpfs", "/tmp:size=64m",
                "--cap-drop", "ALL", "--security-opt", "no-new-privileges", "--user", "65534:65534",
                "-v", dir.resolve("code") + ":/code:" + mode, IMAGE));
        args.addAll(List.of(command));
        long start = System.currentTimeMillis();
        Process p = new ProcessBuilder(args).redirectInput(in.toFile())
                .redirectOutput(out.toFile()).redirectError(err.toFile()).start();
        boolean flooded = false, hung = false;
        while (!p.waitFor(50, TimeUnit.MILLISECONDS)) {
            flooded = Files.size(out) + Files.size(err) > MAX_OUTPUT;
            hung = System.currentTimeMillis() - start > hardLimitSec * 1000L;
            if (flooded || hung) {
                new ProcessBuilder("docker", "rm", "-f", name).start().waitFor();
                p.destroyForcibly().waitFor();
                break;
            }
        }
        flooded = flooded || Files.size(out) + Files.size(err) > MAX_OUTPUT;
        return new Result(hung ? 124 : p.exitValue(), read(out), read(err), flooded, System.currentTimeMillis() - start);
    }

    private static String read(Path file) throws IOException {
        try (var stream = Files.newInputStream(file)) {
            return new String(stream.readNBytes((int) MAX_OUTPUT), StandardCharsets.UTF_8);
        }
    }

    @Override
    public void close() throws IOException {
        try (var paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
        }
    }
}
