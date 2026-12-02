# Niagara Supervisor Manager Constitution

## Core Principles

### I. Clean Code and Simplicity

- Contributors MUST apply SOLID, DRY, KISS, YAGNI, separation of concerns, high cohesion,
  and low coupling.
- Code MUST use meaningful names, focused functions, and clear control flow.
- Contributors MUST avoid unnecessary duplication, excessive complexity, and premature
  abstraction. They MUST prefer the simplest implementation that fully satisfies confirmed
  requirements; possible future use alone MUST NOT justify additional complexity.

### II. Architecture and Project Conventions

- Contributors MUST respect existing architecture, established patterns, and project
  conventions. Implementations MUST use explicit dependencies and clear interfaces.
- Composition MUST be preferred over inheritance where compatible with Niagara Framework
  architectural requirements. Framework-required inheritance takes precedence.
- Established design patterns MUST be used only for a demonstrated need. New layers,
  abstractions, frameworks, or dependencies MUST NOT be introduced when an existing project
  pattern solves the requirement clearly and safely.
- Architecture changes MUST be justified by confirmed requirements, not personal preferences.

### III. Quality, Security, and Reliability

- Changes MUST preserve type safety and use strict typing wherever supported by the language
  and project tooling. Code MUST follow project formatting and linting conventions.
- External input MUST be validated and secure defaults MUST be used. Secrets, passwords,
  tokens, and credentials MUST NOT be hardcoded.
- Errors MUST remain explicit through established error responses, logging, or exception
  handling. Broad exception catches, silent failures, and success-shaped fallbacks MUST NOT
  hide actual failures.
- Dead code and unnecessary dependencies MUST NOT be introduced. Existing dead code and
  unnecessary dependencies MUST be removed when directly within the approved change scope.
- Resource allocation, concurrency, and execution behavior MUST preserve runtime
  reliability. Niagara Framework security mechanisms MUST NOT be bypassed.

### IV. Test-Driven Development (NON-NEGOTIABLE)

All new features, bug fixes, and testable behavioral changes MUST follow red-green-refactor:

1. Write a focused test for the required behavior before modifying production code.
2. Execute it and verify failure for the intended behavioral reason, not a test setup or
   configuration failure.
3. Implement the smallest correct production change that makes the test pass.
4. Refactor only within the affected scope and rerun all relevant tests.

- Bug fixes MUST include regression tests that fail without the fix. Tests MUST cover relevant
  success paths, failure paths, edge cases, and boundary conditions.
- Unit tests MUST use controlled fixtures, test doubles, or mocks instead of external services
  and MUST be deterministic and reproducible.
- Integration tests MUST be used when changed contracts, framework interactions, or Niagara
  runtime behavior cannot be validated through unit tests alone. Mocks MUST NOT be treated
  as sufficient evidence of actual Niagara runtime compatibility.
- Behavior-preserving refactoring MUST start with passing tests covering affected behavior;
  missing behavioral coverage MUST be added before refactoring.
- Tests MUST validate observable behavior and public contracts rather than irrelevant
  implementation details. All applicable tests and quality checks MUST pass before merging.
- Documentation-only changes do not require runtime tests but MUST be checked for accuracy
  and consistency.

**Mandatory Test Coverage**

- Overall production code line coverage MUST be at least 90%. Newly added or modified
  testable production code MUST achieve at least 90% line coverage. Existing coverage MUST
  NOT be reduced by a change.
- Branch coverage MUST be measured and reviewed whenever supported by existing coverage
  tooling. Critical business logic, security-sensitive behavior, error handling, and public
  contracts MUST receive meaningful behavioral testing regardless of overall coverage.
- Tests MUST NOT be created solely to increase coverage metrics without meaningful
  behavioral validation, or assert irrelevant implementation details merely to satisfy
  coverage thresholds.
- Coverage exclusions MUST be explicitly documented, technically justified, and approved by
  a project maintainer; they MUST NOT artificially satisfy the threshold. Generated code or
  framework-generated artifacts MAY be excluded only when justified and approved.
- Coverage MUST be measured with the project's established, compatible coverage tooling.
  Unavailable, incompatible, or non-executable coverage tooling MUST be reported as a
  validation blocker; an unmeasured percentage MUST NOT be assumed or reported as passing.
  Failure to satisfy mandatory coverage requirements MUST block merge.

### V. Documentation

- Public APIs, public contracts, architectural decisions, and non-obvious behavior MUST be
  documented. Documentation MUST remain consistent with implementation and public contracts.
- Contributors MUST prefer self-documenting code over comments that repeat implementation.
  Comments MUST explain non-obvious intent, constraints, or technical decisions.
- Changes affecting configuration, dependencies, public APIs, runtime behavior, or operational
  procedures MUST update relevant documentation. Significant or long-term architectural
  decisions MUST follow established project documentation conventions.

### VI. Git Workflow

- Branches MUST use `<type>/<short-description>`, where type is `feat`, `fix`, `refactor`,
  `docs`, `test`, `chore`, `perf`, or `ci`.
- Commits MUST use Conventional Commits: `<type>(<optional-scope>): <description>`; the scope
  is optional. Commits MUST be atomic, focused, descriptive, and independently understandable.
- Unrelated changes MUST NOT be combined into one commit. Existing worktree changes MUST be
  preserved; contributors MUST NOT overwrite, discard, or revert unrelated changes without
  explicit authorization. Branch names and commit messages MUST accurately represent purpose.

### VII. Development Discipline

- Automated coding agents MUST invoke the `/ponytail` skill before coding tasks, including
  writing, fixing, refactoring, reviewing code, and choosing dependencies. If the skill is
  unavailable, they MUST report the blocker rather than silently bypass this requirement.
  Using the skill MUST NOT weaken any other requirement of this constitution.
- Contributors MUST make the smallest correct change satisfying confirmed requirements and
  preserve backward compatibility unless a breaking change is explicitly approved. Unrelated
  refactoring MUST be avoided.
- Relevant code, tests, documentation, dependencies, and established patterns MUST be
  inspected before choosing a solution. Unclear, incomplete, or conflicting requirements
  MUST be clarified before dependent work proceeds; unverified assumptions MUST NOT be
  treated as facts.
- Known regressions MUST NOT be introduced and existing worktree changes MUST be preserved.
  Contributors MUST review all changes against acceptance criteria and this constitution
  before committing.
- Problems outside approved scope MUST be reported separately, not silently included. Work
  MUST NOT be declared complete while mandatory validation remains blocked or failing.

## Quality Constraints

### Technology and Runtime Compatibility

- Changes MUST retain compatibility with the project's declared Java version, supported
  Niagara Framework versions, and Niagara runtime contracts unless a separately confirmed
  requirement changes that compatibility.
- For Java 8 projects, production code, dependencies, and relevant build outputs MUST remain
  Java 8 compatible. Language features and APIs unavailable in the supported Java version
  MUST NOT be introduced.
- Contributors MUST respect the declared Gradle version and Niagara build toolchain and use
  the existing Gradle/Niagara build and test workflows documented in the repository's README,
  build configuration, or established project documentation.
- Parallel build systems, alternative testing workflows, or additional tooling MUST NOT be
  introduced merely for convenience. Java, Gradle, Niagara Framework, build plugins,
  dependencies, and runtime requirements MUST NOT be upgraded without explicit approval.
- New dependencies MUST be compatible with all supported runtime environments. Framework
  compatibility MUST NOT be sacrificed to simplify implementation, testing, or static
  analysis. Tooling/runtime incompatibilities MUST be reported rather than resolved by
  unauthorized technology upgrades.

### Niagara Framework Constraints

Where applicable:

- Contributors MUST respect Niagara's component model, type system, and architectural
  conventions. Components, services, drivers, and extensions MUST follow applicable lifecycle
  requirements. Properties, actions, topics, slots, facets, and framework metadata MUST
  comply with supported Niagara API contracts.
- Niagara-specific inheritance and component requirements MUST take precedence over generic
  composition preferences when required. Undocumented or unsupported Niagara APIs MUST NOT
  be introduced without explicit approval.
- Module dependencies, runtime profiles, and execution environments MUST remain compatible
  with supported Niagara distributions. Workbench-side and station-side responsibilities
  MUST remain properly separated where applicable.
- Blocking operations MUST NOT be introduced in Niagara execution contexts where they
  compromise responsiveness or runtime stability. Threads, connections, listeners,
  subscriptions, scheduled tasks, and allocated resources MUST be managed and released
  correctly.
- Niagara authentication, authorization, permissions, and security mechanisms MUST be
  respected. Public module contracts, persisted components, station configurations, and
  serialized data MUST remain backward compatible unless explicitly approved otherwise.
- Actual Niagara runtime validation MUST be performed whenever unit tests cannot establish
  framework compatibility or behavioral correctness. Niagara-generated code and
  framework-managed artifacts MUST NOT be modified manually unless the established workflow
  permits it.

### Project-Specific Constraints

The following are configuration and source observations, not proof of successful support or
validation:

- `codebuild/build-config.json` configures Java 8 JDK paths and Niagara 4.15.1.16 and
  4.15.3.28, with 4.15.1.16 as default; `gradle.properties` also points to 4.15.1.16.
  Maintainers MUST confirm the supported runtime and compatibility matrix, including the
  Java target and whether both Niagara versions are supported.
- The Gradle wrapper specifies 7.6.4. The build configuration specifies Gradle 7.6.3 and
  Niagara Gradle/settings plugin versions 7.6.20/7.6.3 for Niagara 4.15.1.16, and Gradle
  7.6.4 and plugin versions 7.6.22/7.6.3 for 4.15.3.28. Maintainers MUST reconcile the
  wrapper/configuration mismatch and confirm the supported build toolchain; configuration
  entries do not prove which versions execute successfully.
- `supervisormanager/niagara-module.xml` declares the `supervisormanager` module with the
  `rt` runtime profile. Its runtime Gradle project declares NRE `nre`, API dependencies
  `baja` and `niagaraDriver`, and test dependency `test-wb`; it applies Niagara's module,
  signing, Bajadoc, annotation-processor, repository, and JaCoCo plugins.
- Niagara component types, properties, and actions are public framework contracts where
  exposed, including the declared supervisor service and remote history sync component.
  Their intended published contracts, persisted compatibility, station/Workbench duties,
  and supported deployment environments require maintainer confirmation.
- `codebuild/build.ps1` provides the existing PowerShell/Gradle compile, `run-tests`,
  `check-coverage`, `build-all`, signing, publishing, and slot generation workflow.
  Configuration uses Windows paths and defines Niagara module-directory and S3 publishing;
  actual access and deployment support are unverified. Signing uses a configured profile.
  Maintainers MUST confirm operational and deployment restrictions.
- The module applies Niagara JaCoCo and declares `test-wb`, but no test files were found in
  the module. The runtime component is configured with `has_tests: false`; the build script
  skips tests and coverage in that case. Its configured threshold is 60%, below the mandatory
  90%, and the script permits coverage skipping. Neither skipped nor incomplete checks prove
  compliance. Overall, changed-code, non-regression, branch and exclusion reporting
  capabilities and actual coverage require verification.
- Maintainers MUST establish compatible, reproducible tests and coverage measurement that
  enforce all mandatory coverage gates without an unauthorized toolchain upgrade; until
  verified, missing coverage evidence is a merge and validation blocker. The build README
  contains examples and claims for another module and MUST be reconciled separately with the
  actual configuration and script. No current test, build, runtime, or coverage result is
  asserted as passing by this constitution.
- `.specify/templates/tasks-template.md` and `.github/skills/speckit-tasks/SKILL.md` describe
  tests as optional, conflicting with the mandatory TDD requirements. Maintainers MUST
  reconcile this guidance; until then, the constitution's testing requirements apply.

### Validation and Quality Gates

- Validation MUST exercise actual acceptance criteria, including public contracts, expected
  behavior, required response shapes where applicable, data structures, failure behavior,
  and measurable limits.
- Tests MUST cover changed behavior without chasing percentages at the expense of meaningful
  verification. The mandatory minimum 90% test coverage MUST be enforced without
  compromising test quality.
- Missing tools, runtime access, dependencies, or incompatible tooling MUST be reported as
  validation blockers. Unexecuted, incomplete, or blocked checks MUST NOT be described as
  passing. All applicable tests, builds, coverage requirements, and static analysis checks
  MUST pass before merge.
- Quality gates MUST use established, compatible project tooling. This constitution MUST NOT
  implicitly mandate a new CI/CD platform, external service, build system, or infrastructure.
  Gates MAY run locally or through existing CI/CD if results are reproducible and documented.
  External services receiving source code, credentials, or sensitive project information
  MUST NOT be introduced without explicit approval.

## Development Workflow

### 1. Understand

- Inspect relevant implementation, tests, documentation, dependencies, and project patterns.
- Verify technological and architectural constraints. Resolve unclear or conflicting
  requirements with the requester before dependent work proceeds.

### 2. Define

- Record confirmed acceptance criteria, the smallest correct implementation scope, and the
  required validation scope.
- Identify relevant compatibility, security, runtime, and coverage requirements.

### 3. Prove the Gap

- Add and execute failing behavioral tests before changing production code; verify the
  failure is for the intended behavioral reason.
- For behavior-preserving refactoring, establish passing characterization tests and add
  missing behavioral coverage before implementation.

### 4. Implement

- Make a surgical change using established patterns and preserving backward compatibility.
- Keep affected callers, public contracts, and documentation consistent; avoid unrelated
  changes.

### 5. Validate

- Rerun focused tests, execute the relevant build, and run applicable static analysis and
  quality checks. Measure coverage and verify the mandatory 90% thresholds and non-regression.
- Expand validation when failures or shared contracts demonstrate the need. Execute Niagara
  runtime or integration tests when required.
- Record exact commands, results, coverage measurements, and remaining blockers in review
  evidence.

### 6. Review

- Review implementation against all constitutional principles and verify acceptance criteria,
  scope, compatibility, security, reliability, and Git workflow compliance.
- Verify coverage and meaningful behavioral tests and confirm no unrelated changes were
  introduced. Work MUST NOT be declared complete while mandatory validation is blocked or
  failing.

Specifications, plans, implementation changes, and code reviews MUST be checked against
this constitution. Quality gates MUST be applied at every relevant stage. A change MUST NOT
proceed to merge with unresolved mandatory requirements, insufficient test coverage, or
failing applicable checks.

## Governance

- This constitution MUST govern project specifications, technical plans, implementation
  tasks, code changes, and reviews. Conflicting project guidance MUST be raised and resolved
  explicitly rather than silently bypassed.
- Every pull request MUST be reviewed for compliance with core principles and applicable
  quality constraints. Compliance MUST be demonstrated by test results, coverage reports,
  build results, and validation evidence, not unsupported assertions.
- Contributors and automated coding agents MUST NOT weaken or bypass constitutional
  requirements to simplify implementation. Any necessary exception MUST be explicitly
  documented and approved by a project maintainer; unresolved mandatory requirements,
  insufficient coverage, and failing applicable checks MUST still block merge.

### Amendments

- Amendments MUST document proposed wording, rationale, affected principles, compatibility
  impact, required transition work, and impact on dependent templates, commands,
  documentation, and workflows.
- A project maintainer MUST approve amendments before merge. Dependent guidance MUST be
  checked for conflicts during review; required updates MUST be tracked explicitly rather
  than applied implicitly.

### Constitution Versioning

- The constitution MUST use semantic versioning: MAJOR for incompatible principle removals
  or redefinitions; MINOR for new principles or materially expanded guidance; PATCH for
  non-semantic clarifications and corrections.
- Each amendment MUST update the constitution version and last-amended date while preserving
  the original ratification date.
- A temporary Sync Impact Report MUST accompany each amendment for review and MUST be removed
  before commit. It MUST identify previous and new versions, modified, added, and removed
  principles, added or removed sections, deferred TODOs, affected dependent templates and
  commands, and required synchronization or transition work.

**Version**: 1.1.1 | **Ratified**: 2026-11-30 | **Last Amended**: 2026-11-30
