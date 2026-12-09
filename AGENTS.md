# Starto Native App (`starto-app`) — Agent Engineering Guide

> **Authoritative Guardrails for AI Agents & Contributors**
> Read this file before creating any module, protocol adapter, domain model, or UI screen in this repository.

## 1. Repository Role & Public/Private Boundary

- **`WHaoxM/starto-app` (Private, this repo)**: Source of truth for the Starto (星途) native mobile client, core domain logic, evolvable protocol adapters, and real backend integration.
- **`WHaoxM/starto-site` (Public)**: Static product landing page (`startoai.top`) and zero-install browser Demo. Never push private backend URLs, secrets, or proprietary client source code to `starto-site`.
- **Internal Demo vs Prod Separation**: Do **NOT** split UI components by public/private. Share 100% of `designsystem/` and `surface/`. Isolate offline Mock vs real backend strictly inside `infra/data-adapter/{mock,remote}/` switched via build flavors (`demo` / `prod`).

## 2. First-Principles Core Domains (Never Slice by UI Tabs)

All business logic belongs to **6 irreducible domains** under `domain/`. Screens and tabs in `surface/` are disposable projections that compose these domains.

| Layer | Domain | Irreducible Responsibility |
| --- | --- | --- |
| **L1** | `domain/identity` | User identity, lifecycle stage state machine (破冰 / 实习 / 秋招), Agent persona, and write/privacy permission boundaries. |
| **L1** | `domain/memory` | Living personal asset graph: experiences, single master resume + JD-tailored diff branches, interview mistakes, external AI memory import. |
| **L1** | `domain/signal` | External world perception & noise filtering: campus + web dual-track MCP ingestion, scheduled polling, relevance scoring. |
| **L2** | `domain/decision` | Career decision computation: skill graphs, job matching, climbing paths, learning priorities, career reports. |
| **L2** | `domain/agent` | Agent runtime: streaming chat, context budget, tool execution, structured card delivery, and the self-evolution feedback loop (`EvolutionEvent`). |
| **L2** | `domain/coaching` | Human-in-the-loop mentor collaboration: mentor matching, context handoff briefs, sharing/sprint/coaching fulfillment. |

## 3. Strict DAG Dependency Rules (Hard Constraint)

1. **Zero Circular Dependencies**:
   - `protocol/` (L0) depends on **nothing**.
   - L1 domains (`identity`, `memory`, `signal`) may depend on `protocol/` (and `memory`/`signal` may depend on `identity`), **never on each other** and **never on L2**.
   - L2 domains (`decision`, `agent`, `coaching`) consume L1 domains and `protocol/`.
   - `surface/` (L3) consumes `domain/` and `designsystem/`; **never** directly imports `protocol/` adapters or `infra/` network/storage implementations.
   - `app/` is the only composition root (DI, navigation, flavor binding).
2. **Component Colocation Rule**:
   - Shared across 2+ surfaces → `designsystem/component/`
   - Shared within a single surface → `surface/<name>/components/`
   - Used by only one screen → keep local to that screen; do not prematurely abstract.

## 4. Evolvable Protocol & Knowledge Engine Isolation (Hard Constraint)

External AI standards (MCP, Agent Skills, A2A, and future standards from major AI labs) and knowledge/skill evolution paradigms change rapidly.

- **Cage All External Standards in `protocol/`**: Never leak raw MCP, A2A, or vendor-specific tool schemas into `domain/` or `surface/`. Always wrap them behind thin ports in `protocol/`.
- **Knowledge Engine Swappability (`protocol/knowledge/`)**:
  - `domain/memory` MUST only depend on the abstract `KnowledgeEngine` port (`read / proposeChange / commit / rollback / evolve`).
  - Current baseline implementation: `protocol/knowledge/llm-wiki/` (Markdown LLM Wiki).
  - Planned evolution target: `protocol/knowledge/evolving-kb/` (self-evolving knowledge base with reflection, confidence updates, and conflict resolution). Upgrading MUST require zero rewrites in `domain/memory` or `surface/`.
- **Evolvable Skills (`protocol/skill/`)**:
  - Support versioned skill definitions, evaluation hooks, and self-improvement proposals.
  - **Evolution Loop Governance**: `domain/agent` emits `EvolutionEvent` from real interaction feedback/evals to propose updates to `protocol/skill` and `protocol/knowledge`, but **every persistent write MUST pass through `domain/identity` permission & user-confirmation boundaries**.

## 5. Architecture Documentation Maintenance

- Any change to layer boundaries, domain definitions, or protocol ports MUST be recorded as a new ADR under `docs/architecture/` and reflected in this `AGENTS.md`.
