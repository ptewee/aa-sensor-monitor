# Release notes (one file per version)

Each published version has its own markdown file:

| Tag | Notes file |
|-----|------------|
| `v1.0.0` | [v1.0.0.md](v1.0.0.md) |

File naming: **`releases/vX.Y.Z.md`** matches the git tag **`vX.Y.Z`** (for example, tag `v2.7.2` uses `releases/v2.7.2.md`).

When cutting a new release:

1. Bump `versionName` / `versionCode` in `app/build.gradle.kts`.
2. Add **`releases/vX.Y.Z.md`** describing **only that version’s** changes (do not reuse another version’s highlights).
3. Add a **`## vX.Y.Z`** section to the root [CHANGELOG.md](../CHANGELOG.md).
4. Tag and push: `git tag vX.Y.Z && git push origin vX.Y.Z` (CI attaches the APK and uses the matching notes file).

The GitHub Release body for `v2.7.2` must come from `releases/v2.7.2.md`, not from `v2.7.0` or generic boilerplate.