# Ponytail / Minimal-Implementation Workflow

Use this as a coding-agent workflow alongside the available Ponytail tooling/skill in your Antigravity environment. Confirm the installed tool's actual command and capabilities before invoking it; do not assume a package name or MCP endpoint.

For every implementation task:
1. State the user outcome and acceptance criteria.
2. Inspect existing code and reuse established patterns.
3. Implement the smallest complete change.
4. Avoid speculative abstractions, unnecessary dependencies, duplicate state, and premature microservices.
5. Keep business rules in tested backend services.
6. Add or update tests for changed behavior.
7. Run formatter, linter, tests, and build.
8. Report what changed, what passed, what failed, and remaining risks.

For Rentigo, prioritize correctness in availability, money calculations, booking state transitions, authorization, and payment webhooks over visual polish.
