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
| **L2** | `domain/community` | Community distillation, creator-published free/paid Skills (SkillPay), bilateral verification loop, and in-app escrow human service fulfillment. |

## 3. Strict DAG Dependency Rules (Hard Constraint)

1. **Zero Circular Dependencies**:
   - `protocol/` (L0) depends on **nothing**.
   - L1 domains (`identity`, `memory`, `signal`) may depend on `protocol/` (and `memory`/`signal` may depend on `identity`), **never on each other** and **never on L2**.
   - L2 domains (`decision`, `agent`, `community`) consume L1 domains and `protocol/`.
   - `surface/` (L3) consumes `domain/` and `designsystem/`; **never** directly imports `protocol/` adapters or `infra/` network/storage implementations.
   - `app/` is the only composition root (DI, navigation, flavor binding).
2. **Component Colocation Rule**:
   - Shared across 2+ surfaces → `designsystem/component/`
   - Shared within a single surface → `surface/<name>/components/`
   - Used by only one screen → keep local to that screen; do not prematurely abstract.

## 4. Evolvable Protocol & Knowledge Engine Isolation (Hard Constraint)

External AI standards (MCP, Agent Skills, A2A, and future standards from major AI labs) and knowledge/skill evolution paradigms change rapidly.

- **Cage All External Standards in `protocol/`**: Never leak raw MCP, A2A, or vendor-specific tool schemas into `domain/` or `surface/`. Always wrap them behind thin ports in `protocol/`.
- **Knowledge Engine Swappability (`protocol/knowledge/`, see ADR-003)**:
  - `domain/memory` MUST only depend on the abstract `KnowledgeTreePort` and `KnowledgeMutationPort` ports (virtual file tree with immutable `raw/` zone and agent-maintained nested `wiki/` zone).
  - Current baseline implementation: `protocol/knowledge/adapter/llm-wiki/` (Markdown + Frontmatter + `[[WikiLink]]` + `index.md`/`log.md`).
  - Planned evolution target: `protocol/knowledge/adapter/evolving-kb/` (self-evolving knowledge base with confidence decay, conflict resolution, and Lint reports). Upgrading MUST require zero rewrites in `domain/memory` or `surface/`.
- **Evolvable Skills (`protocol/skill/`)**:
  - Support versioned **declarative-only** `SKILL.md` definitions (`agentskills.io` compatible), cloud-evaluated proposals, and rollback. Never download or execute untrusted third-party executable `scripts/` on mobile.
  - **Evolution Loop Governance**: `domain/agent` emits `EvolutionEvent` from real interaction feedback/evals to propose updates to `protocol/skill` and `protocol/knowledge`, but **every persistent write MUST pass through `domain/identity` permission & user-confirmation boundaries**.
- **Cloud Runtime vs Mobile Control Plane (`protocol/mcp/`, see ADR-002)**:
  - Heavy MCP execution and scheduled polling run on the cloud backend; mobile `protocol/mcp/` acts as a thin control plane (`CloudMcpControlPort`, `ToolApprovalPort`) plus an on-device native bridge (`DeviceToolBridgePort` / `DeviceToolHandler`, implemented under `infra/device-tools/` for OS calendar, local files, reminders).
  - Custom Remote MCP (HTTPS Streamable HTTP) MUST be proxied by the cloud and default to read-only.

## 5. Architecture & Data Contract Documentation Maintenance

- Any change to layer boundaries, domain definitions, or protocol ports MUST be recorded as a new ADR under `docs/architecture/` and reflected in this `AGENTS.md`.
- Field-level data contracts live under `docs/contracts/` (starting with [`L0-protocol-models.md`](./docs/contracts/L0-protocol-models.md)). All `protocol/` and `domain/` models MUST follow:
  1. **Make Illegal States Unrepresentable & Value Objects**: Use `sealed interface` / `enum` for mutually exclusive states, use value objects (`WikiPath`, `HttpsUrl`, `ApprovalToken`, `SemVer`) over raw primitives for critical boundaries, and keep zero third-party framework/serialization annotations in L0/Domain.
  2. **Avoid Premature Specialization (禁止过早垂直化)**: Never hardcode transient product presets (e.g., 2 fixed career modes, 6 fixed folder enums, or single-purpose UI cards) as rigid closed enums in core data models.
  3. **Orthogonality & Thin Core, Extensible Edge (正交性与通用内核)**: Keep L0/Domain models minimal, orthogonal, and domain-general (`UserFocus`, `ArchiveFolder`, `RichBlock`, `ArtifactRef`); inject vertical career semantics via data configs, templates, tags, and cloud Skills (Open–Closed Principle).
  4. **Ground in Real Product Flows (对照真实原型，严禁空想造模块)**: Always verify against [`prototype/xingtu_trace_prototype.html`](./prototype/xingtu_trace_prototype.html) and actual user journeys before adding any mobile module, port, or button flow. Do NOT invent standalone mobile modules for capabilities that run purely inside the cloud Agent loop (e.g., in MVP, `domain/decision` computation runs in the cloud and delivers results via `domain/agent` chat `RichCard`/`ArtifactRef` and `domain/signal` briefs — no separate mobile `DecisionPort` is needed).
  5. **Explicit User Approval Before Editing (未经明确同意严禁擅自动手)**: Never create, modify, delete files, or run `git commit` / `git push` on your own initiative during design discussions. Always propose and align with the user first, and ONLY execute file/git changes after the user explicitly agrees.
