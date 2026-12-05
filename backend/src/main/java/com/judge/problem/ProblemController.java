package com.judge.problem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/problems")
public class ProblemController {
    private final JdbcTemplate db;

    ProblemController(JdbcTemplate db) { this.db = db; }

    @GetMapping
    List<Map<String, Object>> list() {
        return db.queryForList("SELECT id, title, difficulty FROM problems ORDER BY id");
    }

    @GetMapping("/{id}")
    Map<String, Object> get(@PathVariable int id) {
        var rows = db.queryForList("SELECT id, title, statement, difficulty FROM problems WHERE id=?", id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No such problem");
        var out = new HashMap<>(rows.get(0));
        out.put("samples", db.queryForList("SELECT input, expected_output AS output FROM test_cases WHERE problem_id=? AND is_sample ORDER BY id", id));
        return out;
    }
}
