# How to Create a Team to Use AI-DLC

Source video: https://www.youtube.com/watch?v=-AXU-NxwTp4  
Title: AI-Driven Software Team Structure That Delivers 5x Faster Development | AI-DLC | Taxi Teams

## What this video recommends

The video proposes a small cross-functional "Taxi Team" model to run AI-DLC effectively:

- Keep the core team small (about 4 to 6 people).
- Work together in real time instead of isolated handoffs.
- Use AI as an active execution partner, while humans continuously guide and validate.
- Keep business, architecture, and quality decisions aligned from start to finish.

## Step-by-step: Build your AI-DLC team

## 1) Start with a small core team (4-6 people)

Why:

- Larger teams increase communication overhead and reduce velocity.
- A 4-6 person team can collaborate in real time without chaos.

Action:

- Select only essential roles needed to guide AI and validate outputs.
- Avoid adding specialists full-time unless absolutely required.

## 2) Assign two clear role owners

The model in the video highlights two core leads:

- Product Behavior Lead:
  - Owns inception activities.
  - Leads collaborative requirement/behavior definition.
  - Owns task-plan creation and behavior validation intent.
- Software Systems Lead:
  - Owns construction activities.
  - Leads architectural direction and implementation strategy.
  - Steers technical quality during build.

Action:

- Name one accountable owner per phase.
- Make ownership explicit, but keep full-team participation in all critical decisions.

## 3) Add specialists as "on-demand passengers"

The team stays small, but you bring experts in when needed:

- Security
- Performance
- Compliance
- QA for specialized testing
- UI/UX
- Domain experts (for example, data science)

Action:

- Build a shared specialist bench (internal consulting model).
- Engage specialists across multiple teams instead of embedding everyone permanently.

## 4) Run MOB ceremonies (not isolated handoffs)

The video's key shift is from individual work to collaborative mob sessions.

### MOB Elaboration (Inception)

- Team and AI define behavior requirements together.
- AI suggests options/questions; team validates business intent immediately.
- Outputs can be PRD/user stories/acceptance criteria/specs.

### MOB Programming (Construction)

- Team reviews AI-suggested architecture together in real time.
- After agreement, AI generates implementation code.
- Team performs real-time collaborative verification, not delayed solo reviews.

### Continuous MOB Validation

- Quality validation happens through all phases, led by the most relevant expert for each check.
- Issues are corrected immediately, not saved for late integration.

## 5) Treat documentation/artifacts as first-class inputs to AI

The video stresses that context quality drives AI output quality.

Action:

- Keep requirements, domain model, architecture decisions, and test artifacts in the codebase.
- Update artifacts before code changes when behavior/design changes.
- Ensure every ceremony updates shared context that AI can use in the next phase.

## 6) Define operating rules for your team

Use these rules from day one:

- One destination: every session ties to business outcomes and customer needs.
- Everyone participates in critical sessions.
- AI proposes and generates; humans guide, correct, and approve.
- Decisions are made in-session where possible, not via long async loops.
- No phase handoff without shared understanding and artifact updates.

## 7) Pilot on one product slice

Action:

- Start with one feature stream for 2-4 weeks.
- Use one Taxi Team end-to-end (inception -> construction -> validation).
- Measure baseline vs pilot on:
  - cycle time,
  - rework,
  - integration defects,
  - decision latency,
  - team alignment.

If results improve, replicate the same model to additional streams.

## Example team template

- Product Behavior Lead (1)
- Software Systems Lead (1)
- Engineers/Builders (1-2)
- QA/Validation-capable engineer (1)
- Optional domain specialist (0-1, temporary)

Target core size: 4-6

## Common mistakes to avoid

- Creating large teams and calling it AI-DLC.
- Letting people prompt AI in isolation, then merging late.
- Treating AI as an autopilot instead of a guided driver.
- Skipping artifact maintenance (requirements/design drift from code).
- Delaying validation until after implementation is complete.

## Quick launch checklist

- [ ] Core team size is 4-6.
- [ ] Product Behavior Lead and Software Systems Lead are assigned.
- [ ] Specialist support path is defined (not full-time by default).
- [ ] MOB Elaboration and MOB Programming sessions are scheduled.
- [ ] Artifact update workflow is part of Definition of Done.
- [ ] Real-time validation checkpoints are defined.
- [ ] Pilot metrics are agreed before starting.

## Detailed operating model (practical playbook)

## A) Team charter (write this before kickoff)

Create a 1-page charter so the whole team and AI work from the same intent.

Include:

- Business outcome: what user or revenue impact is expected.
- Success metrics: cycle time, defect escape, rework rate, lead time to decision.
- Scope boundaries: what is in/out for this pilot.
- Architecture guardrails: non-negotiable constraints (security, compliance, performance).
- Definition of Done: artifact updates + code + tests + team validation complete.

Suggested template:

```text
Goal:
Primary user outcome:
Target metric improvement:
In scope:
Out of scope:
Key constraints:
Definition of Done:
```

## B) Role responsibilities in detail

### Product Behavior Lead (PBL)

Accountable for:

- Framing problem statements and user outcomes.
- Leading MOB Elaboration to produce behavior clarity.
- Owning acceptance criteria quality and traceability.
- Preventing business-context drift during construction.

Daily behaviors:

- Bring updated requirements context to sessions.
- Challenge AI output when business intent is unclear.
- Confirm every story has testable behavior outcomes.

### Software Systems Lead (SSL)

Accountable for:

- Guiding architecture and design trade-offs.
- Leading MOB Programming decisions and sequencing.
- Enforcing technical constraints and quality bars.
- Ensuring generated code aligns with domain model and decisions.

Daily behaviors:

- Convert requirement context into technical options.
- Ask AI for alternatives and compare trade-offs as a team.
- Stop implementation when architecture context is insufficient.

### Builders/Engineers

Accountable for:

- Pairing with AI during implementation and tests.
- Raising edge cases in real time during mob sessions.
- Keeping implementation synced with agreed artifacts.

### Validation owner (rotating or fixed)

Accountable for:

- Driving continuous quality checks across phases.
- Coordinating specialist validation when needed.
- Tracking unresolved risk items before release.

## C) Ceremony design with concrete timeboxes

Use short, focused collaborative sessions. Example cadence:

- MOB Elaboration: 60-120 min per feature slice.
- MOB Programming: 90-150 min per build slice.
- MOB Validation: 30-60 min checkpoints, daily or per merged slice.
- Daily sync: 15 min to review alignment risks and context gaps.

### MOB Elaboration agenda (example)

1. Outcome framing (10 min)
2. Requirements walk-through (15 min)
3. AI-generated options/questions review (20 min)
4. Acceptance criteria hardening (20 min)
5. Decision log + artifact update (15 min)

Outputs:

- User stories/PRD updates
- Acceptance criteria
- Business rule clarifications
- Decision log entries

### MOB Programming agenda (example)

1. Architecture option review with AI (20 min)
2. Trade-off selection and constraints check (20 min)
3. AI-assisted code generation in slices (30-60 min)
4. Real-time team verification (20-40 min)
5. Artifact and test update confirmation (15 min)

Outputs:

- Architecture notes
- Implementation code
- Updated tests
- Updated technical artifacts

### MOB Validation agenda (example)

1. Validate behavior vs acceptance criteria
2. Validate architecture and non-functional constraints
3. Validate test depth (happy path + edge + failure)
4. Capture defects/rework actions immediately

## D) Artifact flow (what gets updated and when)

To match the video's principle, keep artifact-first updates when requirements/design shift.

Recommended artifact set:

- Product artifacts: user stories, acceptance criteria, business specs
- Domain artifacts: glossary, domain model, bounded context notes
- Architecture artifacts: decisions, diagrams, API contracts
- Delivery artifacts: test strategy, test cases, runbooks

Update order for changes:

1. Update behavior/design artifact
2. Review in-team for shared understanding
3. Generate/modify code with AI
4. Run validation and tests
5. Commit code + artifact changes together

## E) KPI dashboard for pilot evaluation

Track weekly, compare against baseline.

- Cycle time per feature slice
- Rework percentage
- Defect escape rate
- Time-to-decision for requirements/architecture questions
- Integration defect count
- Throughput (completed validated slices/week)

Simple formulas:

- Rework % = rework hours / total implementation hours
- Defect escape rate = production defects / total defects found
- Decision latency = avg time from question raised to decision logged

## F) 30-60-90 day rollout plan

### First 30 days

- Form one pilot Taxi Team.
- Define charter + metric baseline.
- Run MOB Elaboration and MOB Programming on one feature stream.
- Establish decision log and artifact update discipline.

### Days 31-60

- Stabilize ceremony cadence and roles.
- Bring in specialists on-demand for hard cases.
- Start publishing weekly KPI trends.
- Document recurring AI prompt patterns that work.

### Days 61-90

- Expand to second stream if pilot metrics improve.
- Create reusable templates for charters, ceremonies, and artifacts.
- Standardize governance with minimal bureaucracy.
- Scale internal specialist bench support.

## G) Governance without heavy process

Keep governance lightweight:

- Decision log required for major behavior/architecture choices.
- Explicit owner per phase (PBL for inception, SSL for construction).
- Team-level quality gate before merge/release.
- Weekly KPI review and adjustment.

Avoid:

- Approval chains that slow collaboration.
- Separate documentation backlog that drifts from code.

## H) Anti-patterns and corrective actions

- Anti-pattern: Team is larger than 6 and meetings become status-heavy.
  - Fix: Split into two Taxi Teams by bounded context.
- Anti-pattern: AI outputs accepted without cross-role validation.
  - Fix: Add mandatory real-time review checkpoints.
- Anti-pattern: Requirements and architecture are decided asynchronously by silos.
  - Fix: Move decisions to mob sessions with shared artifact updates.
- Anti-pattern: Specialists permanently embedded, core team bloats.
  - Fix: Use on-demand specialist consulting model.

## I) Ready-to-use meeting checklist

Before each mob session:

- [ ] Objective is linked to business outcome.
- [ ] Required artifacts are visible and current.
- [ ] Decision owner is identified for this phase.
- [ ] AI context includes latest behavior + design decisions.

During session:

- [ ] Alternatives evaluated before final choice.
- [ ] Assumptions and risks are captured.
- [ ] Validation is done in real time.

After session:

- [ ] Decision log updated.
- [ ] Artifacts updated.
- [ ] Code/tests aligned.
- [ ] Follow-up actions assigned with due dates.

---

This guide is based on the structure explained in the linked video and is intended as a practical starting template for adopting AI-DLC team operations.