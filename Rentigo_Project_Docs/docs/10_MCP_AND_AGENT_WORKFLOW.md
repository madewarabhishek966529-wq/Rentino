# MCP & Agent Workflow

This file describes how to use the requested tools conceptually. MCP server names, installation commands, and exposed tool names can change; verify the official current instructions in your Antigravity environment before configuring them. Never paste unknown commands or secrets from unofficial sources.

## Google Stitch
Use Stitch during design discovery:
1. Give it `prompts/STITCH_UI_PROMPT.md`.
2. Generate core screens and a shared design system.
3. Review mobile and desktop layouts.
4. Export or transfer the design output into the web app.
5. Ask Antigravity to implement the generated design while preserving the PRD's behavior and accessibility rules.

## Ponytail
Use the installed Ponytail MCP/skill only after confirming its actual tools and permissions. Apply it to keep changes focused, inspect relevant code, and avoid unnecessary implementation complexity. Do not let a cleanup tool rewrite critical booking/payment logic without tests.

## Unslop
Use the installed Unslop MCP/skill or review workflow to critique UI quality. Feed it `prompts/UNSLOP_REVIEW_PROMPT.md`. Treat its findings as suggestions; validate each change against usability, accessibility, and product requirements.

## Suggested agent sequence
- Product/architecture pass: read all docs and list unresolved decisions.
- Design pass: Stitch screens and tokens.
- Implementation pass: Antigravity builds foundation and customer flows.
- Code-quality pass: Ponytail workflow checks minimality and tests.
- Visual critique pass: Unslop review.
- Verification pass: run acceptance tests and inspect responsive states.

## MCP safety
- Install MCP servers only from trusted publisher instructions.
- Review requested permissions and tool descriptions.
- Do not expose `.env`, tokens, payment secrets, identity documents, or production data to design/review tools.
- Use synthetic data and screenshots with personal data removed.
- Keep a human approval step for destructive actions, production deployments, refunds, and moderation decisions.
