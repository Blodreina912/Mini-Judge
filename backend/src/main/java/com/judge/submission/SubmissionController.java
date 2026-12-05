package com.judge.submission;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {
    record NewSubmission(int problemId, String code) {}

    private final JdbcTemplate db;

    SubmissionController(JdbcTemplate db) { this.db = db; }

    @PostMapping
    Map<String, Long> submit(@RequestBody NewSubmission s) {
        if (s.code() == null || s.code().isBlank() || s.code().length() > 50_000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Code must be 1 to 50000 characters");
        Integer found = db.queryForObject("SELECT count(*) FROM problems WHERE id=?", Integer.class, s.problemId());
        if (found == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such problem");
        Long id = db.queryForObject("INSERT INTO submissions(problem_id, code) VALUES (?,?) RETURNING id", Long.class, s.problemId(), s.code());
        return Map.of("id", id);
    }

    @GetMapping
    List<Map<String, Object>> history() {
        return db.queryForList("SELECT s.id, p.title, s.status, s.verdict, s.runtime_ms AS \"runtimeMs\" FROM submissions s JOIN problems p ON p.id=s.problem_id ORDER BY s.id DESC LIMIT 20");
    }

    @GetMapping("/{id}")
    Map<String, Object> get(@PathVariable long id) {
        var rows = db.queryForList("SELECT id, status, verdict, runtime_ms AS \"runtimeMs\", details FROM submissions WHERE id=?", id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such submission");
        return rows.get(0);
    }
}
