# Release notes (per version)

Each GitHub release **must** use the notes file for **that exact version**.

| Git tag   | Notes file              |
|-----------|-------------------------|
| `v1.0.0`  | [v1.0.0.md](v1.0.0.md)  |

## Adding a new release (e.g. v2.7.2)

1. Bump `versionName` / `versionCode` in `app/build.gradle.kts`.
2. Create **`release-notes/v2.7.2.md`** (match the tag without `v` prefix).
3. Add a **2.7.2** section to [CHANGELOG.md](../CHANGELOG.md) — do not reuse text from 2.7.0 or another version.
4. Tag and push: `git tag v2.7.2 && git push origin v2.7.2`  
   CI reads `release-notes/v2.7.2.md` for the GitHub Release body.

If the notes file for a tag is missing, the release workflow fails instead of publishing stale notes.