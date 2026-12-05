# Mini Judge

A small online judge for Java. Submit a solution, let it run in an isolated container and get a verdict back.

> **Status:** work in progress. This README describes the planned design.

## Why

I wanted to understand what happens after you hit Submit on a coding site: queuing, compiling, running untrusted code safely and judging the output.

## Features

- [ ] Problem list with sample test cases
- [ ] Code editor for Java
- [ ] Background submission queue
- [ ] Sandboxed execution with time and memory limits
- [ ] Verdicts for each submission
- [ ] Submission history

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React |
| Backend | Java, Spring Boot |
| Database | PostgreSQL (also holds the queue) |
| Sandbox | Docker |

## How it works

```
React -> API -> submissions table (queue) -> Worker -> Docker sandbox
                         ^                                  |
                         +----------- verdict --------------+
```

1. The API saves a submission as `QUEUED`.
2. A worker claims it using `FOR UPDATE SKIP LOCKED`.
3. The code is compiled and run against each test case in a container.
4. The worker compares the output and saves the verdict.

## Verdicts

| Code | Meaning |
|---|---|
| `AC` | Accepted |
| `WA` | Wrong Answer |
| `TLE` | Time Limit Exceeded |
| `MLE` | Memory Limit Exceeded |
| `RE` | Runtime Error |
| `CE` | Compile Error |

## Sandbox rules

- No network access
- Non-root user
- Limits on CPU, memory, process count, run time and output size
- Read-only filesystem apart from a small temporary directory
- Container removed after each run

Docker alone is not a strong enough boundary for a public judge. Run this locally unless you add stronger isolation.

## Planned project structure

```
mini-judge/
├── backend/src/main/java/com/judge/
│   ├── problem/
│   ├── submission/
│   ├── worker/
│   └── sandbox/
├── frontend/src/
├── sandbox/Dockerfile
├── docker-compose.yml
└── README.md
```

## Planned API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/problems` | List problems |
| GET | `/api/problems/{id}` | Problem details and samples |
| POST | `/api/submissions` | Submit code |
| GET | `/api/submissions/{id}` | Check status and verdict |
| GET | `/api/submissions` | History |

## Data model

```
problems(id, title, statement, difficulty, time_limit_ms, memory_limit_mb)
test_cases(id, problem_id, input, expected_output, is_sample)
submissions(id, problem_id, code, status, verdict, runtime_ms, created_at)
```

## Getting started

Setup steps will be added once the first version runs.

## Roadmap

- User accounts
- C++ and Python support
- Leaderboard
- Live status updates

## License

MIT
