# CI and Versioning Plan

## Goal

Add pull-request CI and a reviewed, repeatable release process using GitHub
Actions, merge commits, Semantic Versioning, Conventional Commits, Spotless, and
an automatically maintained `Changelog.md`.

This is a plan only; workflows, hooks, release configuration, and repository
settings remain unchanged until implementation.

## Current state

- The project is a multi-module Gradle build using JDK 21 and Gradle 9.9.3.
- Spotless is already configured in the build logic; its formatting rules cover
  Kotlin, Java, and Gradle Kotlin scripts.
- The project version is currently set to `0.1.0` in
  `build-logic/src/main/kotlin/homelab.base-conventions.gradle.kts`.
- Recent commits use `feat:`-style prefixes, though some historical messages
  use other formats.
- There are no tracked GitHub Actions workflows, tracked Git hooks, changelog,
  or Git tags.

## Decisions

| Area | Decision |
| --- | --- |
| Branching | Use pull requests into `main`; run CI before merge. |
| GitHub merge method | Use merge commits. Disable squash and rebase merging so the repository follows one merge strategy. |
| Commit messages | Require Conventional Commits, including a recognized type and description; require breaking changes to use `!` and/or a `BREAKING CHANGE:` footer. |
| Formatting hook | Run the existing Gradle `spotlessApply` task from a tracked pre-commit hook. |
| Versions and changelog | Use Release Please to derive SemVer releases and `Changelog.md` entries from Conventional Commits; review release changes in a release PR before tagging. |

## Implementation plan

### 1. Establish release policy and baseline

1. Confirm that `0.1.0` is the intended starting release. Since there are no
   tags, create the agreed baseline tag (recommended: `v0.1.0`) before enabling
   automated release calculation. Do not silently interpret the entire
   untagged history as changes since the last release.
2. Make the project version a single source of truth consumed by the Gradle
   build and updated by the release automation. Preserve `0.1.0` as the initial
   value.
3. Define bump rules: `fix` produces PATCH, `feat` produces MINOR, and breaking
   changes produce MAJOR after `1.0.0`. While the project remains `0.y.z`,
   breaking changes advance the pre-1.0 MINOR version.
   Other commit types do not cause a release unless they
   contain a breaking-change marker.
4. Configure the Release Please GitHub Action to create a reviewed release PR,
   update the Gradle version source and `Changelog.md`, and publish a version
   tag and GitHub Release when that PR is merged. Verify support for the
   current version assignment in the build logic; if it is unsupported, move
   the version to a single machine-updatable source consumed by Gradle.

### 2. Add local hooks and contributor instructions

1. Add a tracked `.githooks/pre-commit` hook that runs
   `./gradlew spotlessApply` from the repository root.
2. If formatting changes files, stop the commit and instruct the contributor
   to review and stage those changes before retrying. Do not stage unrelated
   working-tree changes automatically.
3. Add a tracked `.githooks/commit-msg` hook that validates the Conventional
   Commit header and the breaking-change marker syntax. Keep its accepted type
   list aligned with the CI validator and release parser.
4. Document the one-time local setup (`git config core.hooksPath .githooks`),
   the required commit format, and the behavior of the formatting hook in the
   contributor documentation.

### 3. Add pull-request CI

1. Add a GitHub Actions workflow for pull requests targeting `main`, including
   opened, synchronize, and reopened events.
2. Use the Gradle wrapper and JDK 21. Run the existing formatting verification
   (`spotlessCheck`) and project checks/tests; inspect the task graph to ensure
   the root invocation covers every module and does not rely on an implicit
   aggregation that is absent.
3. Validate all commits introduced by the PR against the same Conventional
   Commit rules used by the local hook. Permit merge commits in the PR branch
   where applicable, but validate their constituent commits.
4. Use least-privilege workflow permissions, pin third-party actions to
   reviewed immutable references, set job timeouts, and cancel superseded PR
   runs.

### 4. Add release automation

1. Run Release Please only for updates to `main`. Analyze merged Conventional
   Commits since the previous release tag.
2. Create or update a release PR with the next SemVer version and generated
   `Changelog.md`; require review before that PR is merged.
3. On release-PR merge, create the matching `vMAJOR.MINOR.PATCH` tag and GitHub
   Release. Ensure reruns are idempotent and do not produce duplicate tags or
   releases.
4. Grant write permissions only to the release workflow and only for the
   resources it needs (release PRs, repository contents/tags, and GitHub
   Releases). Do not expose write tokens to pull-request code.

### 5. Protect `main` and verify the rollout

1. Require pull requests and the CI status checks before merging; disallow
   force pushes and deletion of `main`. Configure the allowed merge method as
   merge commits only.
2. Verify a malformed commit message fails both local validation and CI, while
   a valid Conventional Commit passes.
3. Verify the pre-commit hook invokes `spotlessApply`; when formatting changes
   a file, confirm the first commit is blocked until the contributor stages the
   reviewed result.
4. In a test branch or dry run, verify `fix`, `feat`, and breaking-change
   commits produce the agreed version increments, update the changelog, and
   create exactly one matching tag/release after approval.
5. Confirm the full Gradle checks pass on a clean checkout and that release
   workflows have no write permission on pull-request runs.

## Acceptance criteria

- A PR into `main` cannot merge until all required CI checks pass.
- GitHub offers merge commits as the only merge method.
- Local hooks format with `spotlessApply` and reject invalid commit headers;
  CI independently enforces the same commit convention.
- Version calculation follows the documented SemVer rules, including the
  pre-1.0 policy.
- A reviewed release PR updates the single version source and `Changelog.md`;
  merging it creates one matching Git tag and GitHub Release.
- The initial release baseline is explicit, and the workflow does not infer a
  release from untagged historical commits.

## References

- [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/)
- [Semantic Versioning 2.0.0](https://semver.org/)
- [Release Please](https://github.com/googleapis/release-please)
- [GitHub Actions documentation](https://docs.github.com/actions)
