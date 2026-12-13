# AI Usage

## Agent setup

Single-agent workflow with specialized review gates, orchestrated through
`AGENTS.md` and project Agent Skills (`.agents/skills/`):

- **Main (BUILD) agent** — plans and implements all changes: schema
  migrations, persistence, service layer, REST API, and tests.
- **`enhanced-review` skill** — a rigorous review pass over every
  production-code change: requirement compliance, boundary validation, and
  a 100-point quality score with a mandatory handoff back to the BUILD agent
  when the score is below 90.
- **`check-calculator-unchanged` skill** — an independent integrity gate that
  verifies the protected calculator and its characterization tests have not
  regressed.

The workflow is documented in `AGENTS.md`; each review gate runs as a
separate step after the relevant tests pass.

## Models used

- **KIMI-K3.1** — main implementation and review agent.

## Cost

- Approximate spend: **~10% of the 5-hour rolling subscription quota**
  (subscription-based; exact token counts are not tracked).