# Architecture Analysis Index

## Implementation Guide

This index is not the full contract. Do not implement from this file alone; follow the listed artifact paths below.

### Global artifacts

- `project-structure.md`
  - Who reads: all analysis/design/implementation workers.
  - Use for: existing Android modules, layers, screens, application entry, and source counts.
- `tech-stack.md`
  - Who reads: backend/frontend integration workers.
  - Use for: existing Kotlin/Android versions and missing HTTP/runtime configuration.
- `data-model.md`
  - Who reads: identity, materials, and evaluation workers.
  - Use for: exact current SQLite columns and semantic constraints; do not infer database foreign keys that are absent.
- `unit_graph.yaml`
  - Who reads: all workers.
  - Use for: screen-module boundaries, entry points, shared references, and route dependencies.
- `migration_boundary.yaml`
  - Who reads: all workers.
  - Use for: phased scope and the requirement not to discard local data before remote cutover.
- `wire_contracts.yaml`
  - Who reads: API/backend and Android remote-adapter workers.
  - Use for: proposed REST operations derived from current UI. These are proposals, not existing or running endpoints.
- `shared_modules.yaml`
  - Who reads: workers that touch shared navigation, repository, data, model, or Compose modules.
  - Filter rows by `used_by_units`; check each unit's `shared_refs.used_fields` subset.
- `cross_unit_state.yaml`
  - Who reads: auth, assignment, student-activity, and review workers.
  - Filter flows where `writer.unit` or `reader.unit` matches the assigned unit.
- `seams.yaml`
  - Who reads: Android API-integration and backend cutover workers.
  - Filter rows by `cut_between`; honor the frozen-side rule and bridge mappings.

### Source-module units

The units below group screens that share one Kotlin source file. `unit_decomposition.yaml` records possible later splits; it does not commit service count or ownership.

#### `android-entry`

- External trigger: Android launcher activity.
- Read: `units/android-entry/behavior.yaml`, `units/android-entry/bindings.yaml`, `units/android-entry/unit_decomposition.yaml`.
- Filter global rows: `unit_graph.yaml` by `name`; `shared_modules.yaml` by `used_by_units`; `cross_unit_state.yaml` by writer/reader.
- Evidence when implemented: launch, role-based landing, navigation/logout, and Android network configuration tests.

#### `authentication-ui`

- External triggers: login and student registration.
- Read: `units/authentication-ui/behavior.yaml`, `units/authentication-ui/bindings.yaml`, `units/authentication-ui/unit_decomposition.yaml`.
- Filter global rows: matching `unit`; repository and domain `shared_refs`; cross-unit user/session flows.
- Evidence when implemented: valid/invalid login, student registration, duplicate/invalid input, JWT expiry/role enforcement, persistence.

#### `psychologist-workflows`

- External triggers: psychologist dashboard, catalog/detail/edit, assignment creation, code display.
- Read: `units/psychologist-workflows/behavior.yaml`, `units/psychologist-workflows/bindings.yaml`, `units/psychologist-workflows/unit_decomposition.yaml`.
- Filter global rows: matching `unit`; `wire_contracts.yaml` for material/assignment proposals; assignment state flow; repository/data refs.
- Evidence when implemented: authorized material reads/writes, assigned owner/course/material persisted, code generated only after successful creation.

#### `student-evaluation`

- External triggers: code redemption, instructions, questionnaire, response submission, completion.
- Read: `units/student-evaluation/behavior.yaml`, `units/student-evaluation/bindings.yaml`, `units/student-evaluation/unit_decomposition.yaml`.
- Filter global rows: matching `unit`; redemption/submission proposals; assignment-code and response-to-review flows; repository/domain refs.
- Evidence when implemented: ownership rejection, invalid/used/unavailable code, resume behavior, all-answer validation, persisted responses and state.

#### `application-review`

- External triggers: psychologist monitoring, response/result detail, observation/review, history.
- Read: `units/application-review/behavior.yaml`, `units/application-review/bindings.yaml`, `units/application-review/unit_decomposition.yaml`.
- Filter global rows: matching `unit`; review/history contracts, student-response flow, and repository/domain refs.
- Evidence when implemented: role/owner-protected results, exact answers and score, observation persistence, reviewed transition, audit reads.

#### `profile-privacy`

- External triggers: authenticated profile and privacy information.
- Read: `units/profile-privacy/behavior.yaml`, `units/profile-privacy/bindings.yaml`, `units/profile-privacy/unit_decomposition.yaml`.
- Filter global rows: matching `unit`; authenticated user profile contract and shared session/domain refs.
- Evidence when implemented: profile returns only token subject's identity; no edit behavior is added without a requirement.

## Proposed service direction (not a committed implementation)

The code evidence supports exploring three business services: identity/authentication, materials/instruments, and evaluation workflow. Keep assignments, codes, responses, score, observations, and review state together initially to avoid splitting one state machine and write into multiple databases. API Gateway is a candidate for a single Android base URL; service discovery/config server are not required for a small fixed local topology. Confirm this proposal before backend implementation.
