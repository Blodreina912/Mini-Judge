package com.judge.worker;

import com.judge.sandbox.DockerSandbox;
import java.util.Map;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class JudgeWorker {
    private final JdbcTemplate db;

    JudgeWorker(JdbcTemplate db) { this.db = db; }

    /** Requeues anything left half-done by a restart. Assumes a single backend instance. */
    @EventListener(ApplicationReadyEvent.class)
    public void recover() {
        db.update("UPDATE submissions SET status='QUEUED' WHERE status='RUNNING'");
    }

    @Scheduled(fixedDelay = 1000)
    public void next() {
        var claimed = db.queryForList("""
            UPDATE submissions SET status='RUNNING' WHERE id = (
              SELECT id FROM submissions WHERE status='QUEUED' ORDER BY id FOR UPDATE SKIP LOCKED LIMIT 1
            ) RETURNING id, problem_id, code""");
        if (claimed.isEmpty()) return;
        Map<String, Object> s = claimed.get(0);
        try {
            judge(s);
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            finish(s, "IE", 0, "Judge error: " + e.getMessage());
        }
    }

    private void judge(Map<String, Object> s) throws Exception {
        var problem = db.queryForMap("SELECT time_limit_ms, memory_limit_mb FROM problems WHERE id=?", s.get("problem_id"));
        var tests = db.queryForList("SELECT input, expected_output FROM test_cases WHERE problem_id=? ORDER BY id", s.get("problem_id"));
        try (var box = new DockerSandbox((String) s.get("code"))) {
            var build = box.compile();
            if (build.exitCode() >= 125 && build.exitCode() <= 127) {
                finish(s, "IE", 0, "Docker could not run: " + build.error());
                return;
            }
            if (build.exitCode() != 0) {
                finish(s, "CE", 0, build.error());
                return;
            }
            long slowest = 0;
            for (int i = 0; i < tests.size(); i++) {
                var r = box.run((String) tests.get(i).get("input"), (int) problem.get("time_limit_ms"), (int) problem.get("memory_limit_mb"));
                slowest = Math.max(slowest, r.millis());
                String verdict = Verdicts.of(r, (String) tests.get(i).get("expected_output"));
                if (!verdict.equals("AC")) {
                    finish(s, verdict, slowest, "Failed on test " + (i + 1));
                    return;
                }
            }
            finish(s, "AC", slowest, "Passed " + tests.size() + " tests");
        }
    }

    private void finish(Map<String, Object> s, String verdict, long millis, String details) {
        String text = details.replace("\u0000", "");
        db.update("UPDATE submissions SET status='DONE', verdict=?, runtime_ms=?, details=? WHERE id=?",
                verdict, (int) millis, text.substring(0, Math.min(text.length(), 4000)), s.get("id"));
    }
}
