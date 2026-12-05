package com.judge.worker;

import com.judge.sandbox.DockerSandbox.Result;

public final class Verdicts {
    private Verdicts() {}

    public static String of(Result r, String expected) {
        if (r.tooMuchOutput()) return "RE";
        if (r.exitCode() == 124) return "TLE";
        if (r.exitCode() == 137 || r.error().contains("java.lang.OutOfMemoryError")) return "MLE";
        if (r.exitCode() != 0) return "RE";
        return normalise(r.output()).equals(normalise(expected)) ? "AC" : "WA";
    }

    /** Ignores trailing spaces on each line and trailing blank lines. */
    static String normalise(String s) {
        return s.replace("\r", "").replaceAll("(?m)[ \t]+$", "").stripTrailing();
    }
}
