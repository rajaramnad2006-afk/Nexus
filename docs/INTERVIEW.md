# Be ready to explain these

1. **Why a modular monolith?** One developer, one database, simpler deploys; packages can be split later.
2. **How do you stop AI from running anything dangerous?** The LLM only returns data. Steps are a Java enum,
   `DefinitionValidator` checks them, `ExecutionAgent` maps each to one fixed method.
3. **What if the same message is delivered twice?** `claim()` is a conditional UPDATE, so one worker wins.
   Events have a unique idempotency key; saved records and notifications are unique per execution.
4. **How do retries work?** Per step, exponential backoff (1s, 2s), 3 attempts. Bad input is not retried.
5. **What does replay do?** Context and next step index are saved after each step, so it resumes there.
6. **Why dispatch after commit?** Otherwise a worker may look for a row that is not visible yet.
7. **What if publishing to the queue fails?** The row stays PENDING; a scheduled job dispatches it again.
8. **Cancel vs finish race?** `finish()` updates only rows still RUNNING.
9. **Why is there no transaction around a whole run?** It would hold a DB connection during slow LLM calls.
10. **How is data isolated between users?** Every query filters by user id; others' records return 404.
11. **What would you change to scale?** Redis rate limiting and pub/sub for WebSocket, an outbox table,
    leases instead of restart recovery.

## Practice before you apply
- Put a breakpoint in `WorkflowEngine.run` and follow one complaint end to end.
- Add a new step type yourself (for example `ESCALATE`) with a test. Interviewers often ask for changes.
- Throw an exception in `NotificationService.send`, watch the retries, remove it and press Retry.

## Resume bullets (use only after you have run and tested each item)
- Built a workflow automation platform (Java, Spring Boot, MySQL) that converts plain-English
  instructions into validated workflows using Spring AI.
- Designed an execution engine with conditional steps, exponential-backoff retries and resumable replay.
- Implemented background processing with RabbitMQ, a Dead Letter Queue and idempotent consumers.
- Secured REST APIs with Spring Security, JWT, role-based access and rate limiting.
- Added a React dashboard with WebSocket updates; containerised with Docker and CI in GitHub Actions.
