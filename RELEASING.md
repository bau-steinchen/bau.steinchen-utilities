# Release process

Releases are automated with [release-please](https://github.com/googleapis/release-please) and GitHub Actions.
Release notes and `CHANGELOG.md` are generated from the commit messages.

The project language is English: commit messages, PR titles and release notes are written in English.

## One-time setup

1. **Let Actions open PRs**: under *Settings → Actions → General → Workflow permissions* enable
   "Read and write permissions" and "Allow GitHub Actions to create and approve pull requests".
   Otherwise release-please cannot open the release PR.
2. **CurseForge (optional)**: the upload is skipped until both are set.
   - `CURSEFORGE_TOKEN`: create one on CurseForge under *Account → API Tokens* and store it under
     *Settings → Secrets and variables → Actions → Secrets*.
   - `CURSEFORGE_PROJECT_ID`: the number from *About Project* on the CurseForge project page, stored under
     *Settings → Secrets and variables → Actions → Variables*.

## Commit messages (Conventional Commits)

Only these prefixes end up in the release notes and decide the next version:

| Prefix | Meaning | Version (while < 1.0) |
|---|---|---|
| `feat: …` | new feature | 0.0.1 → 0.0.2 |
| `fix: …` | bug fix | 0.0.1 → 0.0.2 |
| `feat!: …` or `BREAKING CHANGE:` in the body | incompatible change | 0.0.1 → 0.1.0 |
| `docs:`, `chore:`, `ci:`, `refactor:`, `test:`, `build:` | not shown in the notes | none |

When a PR is merged with **squash**, the PR title becomes the commit message, so write the PR title in the same format,
e.g. `feat: add decorative stone blocks`.

The first release is `0.0.1` (`initial-version` in `release-please-config.json`).

## Making a release

1. Changes land on `master`. release-please then opens or updates a PR **"chore(master): release 0.0.x"** with the new
   version in `gradle.properties` and the new section in `CHANGELOG.md`.
2. When you want to publish: merge that release PR. This is the only manual step.
3. Then, automatically:
   - tag `v0.0.x` and a GitHub release with the release notes,
   - `./gradlew build`, the jar is attached to the GitHub release,
   - upload to CurseForge (if set up) with changelog, release type, game version 1.21.1, NeoForge and Java 21.

An existing release can be uploaded again via *Actions → Publish → Run workflow* with its tag, e.g. `v0.0.1`.

## Beta or release

In `gradle.properties`:

```properties
release_type=beta
```

Allowed values are `alpha`, `beta` and `release`. With `alpha`/`beta` the file is marked as beta on CurseForge and the
GitHub release as a *pre-release*. Switch to `release` for the first stable version.
