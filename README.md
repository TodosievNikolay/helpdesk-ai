# helpdesk-ai

[![CI](https://github.com/TodosievNikolay/helpdesk-ai/actions/workflows/ci.yml/badge.svg)](https://github.com/TodosievNikolay/helpdesk-ai/actions/workflows/ci.yml)

An IT helpdesk REST API where every new ticket is triaged automatically: category, priority and a one-line
summary are proposed by **Claude** (official Anthropic Java SDK), validated, and checked by deterministic
guardrails. When the model is unavailable or unsure, the system degrades to keyword rules and sends the ticket to a human.

The point of the project is not "call an LLM", but **how to use LLM output safely in a backend**:
structured outputs, validation, fallbacks, prompt-injection defence, PII masking, human review and measuring quality.

**Stack:** Java 21 · Spring Boot 3.5 · Spring Security (JWT resource server) · Spring Data JPA · PostgreSQL 17 · Flyway ·
Anthropic Java SDK · JUnit 5 · Mockito · Testcontainers · Docker · GitHub Actions

## How a ticket is triaged

```mermaid
flowchart LR
    A[POST /api/tickets] --> B{AI enabled?}
    B -- no --> R[Keyword rules]
    B -- yes --> M[Mask PII] --> L[Claude<br/>structured output]
    L -- refusal / max_tokens / timeout / invalid --> F[Keyword rules<br/>RULES_FALLBACK]
    L -- ok --> V[Bean Validation]
    V -- invalid --> F
    V -- ok --> G
    R --> G[Priority guardrail]
    F --> G
    G --> N{confidence < 0.6<br/>or fallback<br/>or escalated?}
    N -- yes --> Q[needsReview = true<br/>agent queue]
    N -- no --> S[Saved]
    Q --> S
```

## Validating AI output

| Risk | What the code does |
|---|---|
| Malformed answer | **Structured outputs**: the JSON schema is generated from the `TriageResult` record, so the model must answer in that shape. The SDK also validates the schema locally (a unit test caught an enum annotation it rejects). |
| Well-formed but wrong values | Every answer goes through **Bean Validation** again (`confidence` in 0..1, non-blank summary). An invalid answer is discarded. |
| Model refuses or is cut off | `stop_reason` is checked before the content is read: `refusal` and `max_tokens` become a `TriageException`. Server-side **refusal fallbacks** are enabled (the API retries on a fallback model). |
| API down or slow | 30 s timeout, 1 retry, then the **rule-based classifier** takes over. Creating a ticket never fails because of the AI provider. |
| Prompt injection | Ticket text is wrapped in `<ticket>` tags with `<` `>` escaped, the system prompt says it is untrusted data, and the **priority guardrail** is plain code: "data breach", "hacked" or "outage" always mean at least HIGH, whatever the model says. |
| Personal data sent to a third party | E-mails, IBANs, card numbers (Luhn-checked) and phone numbers are **masked** before the call. |
| Uncertain answers | Low confidence, a fallback or a guardrail escalation sets `needsReview`, which feeds the agents' queue. |
| Quality drifting over time | Agents' corrections are stored as `humanOverride`; `GET /api/admin/triage-stats` reports the share of LLM decisions that humans had to fix. |
| "Is the model better than the simple solution?" | A labelled dataset (`src/test/resources/eval/triage-eval.csv`, 40 tickets including tricky ones). `TriageEvalTest` runs the rules on it in every build (currently 83 % category accuracy). `LlmTriageEvalIT` runs Claude on the same data and must beat the rules. |

## Other design decisions

| Decision | Why |
|---|---|
| LLM call **outside** the database transaction | A transaction held open for seconds while waiting for a remote API would exhaust the connection pool. Triage runs first, then a short save. |
| Virtual threads (`spring.threads.virtual.enabled`) | Requests mostly wait on I/O (LLM, DB); virtual threads make that waiting cheap. |
| Stateless JWT with Spring Security only | `oauth2-resource-server` + Nimbus, HS256, roles in a claim. No session, no extra JWT library. Tested: round-trip, tampered payload, wrong key. |
| Another customer's ticket → **404**, not 403 | A 403 would confirm that the id exists. |
| Status changes as a state machine in the entity | `OPEN → IN_PROGRESS → RESOLVED → CLOSED` (plus reopen); invalid transitions give 409. |
| `@Version` optimistic locking | Two agents editing the same ticket: the second gets 409 instead of silently overwriting. |
| Errors as RFC 9457 Problem Details | One consistent error format for clients. |
| Official Anthropic SDK instead of Spring AI | Direct access to structured outputs, stop reasons and refusal fallbacks; newer models reject sampling parameters that generic clients send by default. |

## Run it

```bash
docker compose up -d --build          # API on http://localhost:8083, Swagger UI at /swagger-ui.html
```

Demo users: `customer`, `agent`, `admin`, password `demo-password` (local demo data only; turn off with `DEMO_DATA=false`).
Example requests: [`http/helpdesk.http`](http/helpdesk.http).

**Without an API key** the app works fully with rule-based triage (`AI_ENABLED=false`, the default).
**With Claude:** sign in with `ant auth login` (or set `ANTHROPIC_API_KEY`), then start with `AI_ENABLED=true`.
Credentials are read from the environment only; they are never stored in code or configuration files.

## Tests

```bash
./mvnw verify
```

- **Unit:** PII masking, rules, guardrail, triage orchestration (fallback, review flag), the LLM classifier with a mocked SDK client (refusal, cut-off, invalid answer, API error, tag escaping, masking, request parameters), ticket state machine, JWT.
- **Web slice:** `@WebMvcTest` with the real security config: 401 without a token, 403 for customers on agent endpoints, admin-only statistics, validation errors.
- **Integration:** `HelpdeskIT`, the whole app against PostgreSQL in Testcontainers (skipped when Docker is not available).
- **LLM evaluation:** `RUN_LLM_EVAL=true ./mvnw verify` after authenticating; makes about 40 small API calls.

## Limitations and next steps

- The rules and the evaluation set were written by the same person, so the 83 % baseline is optimistic; real tickets labelled by agents would be a better dataset.
- Model-reported confidence is not well calibrated. It is used only as one of three review signals, and the override rate is the metric to watch.
- PII is masked on the way to the LLM, but the ticket is stored as written. Card numbers should be masked at rest too (PCI DSS).
- Triage is synchronous. Under high load it could move to a queue (ticket saved immediately as "triage pending").
- The LLM evaluation was not run in CI because it needs paid API access.

## How this was built

Built with an AI coding assistant (Claude Code) and reviewed by me. The behaviour above is covered by the tests listed. I ran
the API against a real PostgreSQL 17 and checked the flows by hand: login, triage, guardrail escalation, 404 for other
customers' tickets, role checks, invalid transitions. The Claude path is tested against a mocked SDK client; I did not run it against the live API.
