# Releasing

A release is a tag. Push `v0.4.5` and CI tests what has not been tested for
that tree, publishes `io.kontour:ui`, `io.kontour:ui-nav3`,
`io.kontour:ui-charts` (from 0.5.0) and `io.kontour:haptics` at `0.4.5` to
Kontour's Maven repository,
**`https://maven.kontour.io`**, and deploys the documentation labelled with it.
Nothing else publishes.

```sh
git tag v0.4.5
git push origin v0.4.5
```

Before tagging:

1. The changelog's `## Unreleased` becomes `## 0.4.5 — <date>`, with a
   paragraph under it saying what the release is mostly about and a fresh
   empty `## Unreleased` above it, and [`migrating.md`](../content/migrating.md)
   has a section for every break in it. The README and
   [`installing.md`](../content/installing.md) install the new
   version: they name the last release, so they move in the release's own
   commit and not before.
2. `compose/gradlew -p compose :ui:coordinate -Pkontour.version=0.4.5` shows what the tag will
   publish; without the property it is the snapshot an untagged build is.
3. The API dumps are current: `compose/gradlew -p compose checkKotlinAbi`.

The version rule — a tag, `-Pkontour.version`, or a snapshot — and the reasons
for it are in [`compose/buildSrc/src/main/kotlin/KontourPublishing.kt`](../../compose/buildSrc/src/main/kotlin/KontourPublishing.kt).
What CI runs for a tag, and what it skips because `main` already ran it, is in
[`testing.md`](testing.md#what-ci-actually-runs-and-what-it-does-not-run-twice).

## The repository

`maven.kontour.io` is an R2 bucket, public through its custom domain, holding
nothing but files laid out the way Maven lays them out — the same bucket
serves `kontour-labs/tabler`'s icons. An app reads it with no token, and it
is the only place Gradle is told to look for `io.kontour`
([installing](../content/installing.md#the-repositories)).

The `publish` job, through [`.github/scripts/r2-release.sh`](../../.github/scripts/r2-release.sh):

1. **Refuses a version that is already there.** A released version is never
   replaced: an app that resolved it once must get the same files every time.
   A release that went out wrong is fixed forward, with the next patch.
2. **Fetches each artifact's `maven-metadata.xml`** into `compose/build/release-repo`,
   so that Gradle publishing there adds the new version to the list rather than
   writing a list of one.
3. **Publishes** into `compose/build/release-repo` — `publishAllPublicationsToReleaseRepository`.
4. **Uploads** the new files, cached for a year, and then the version lists,
   cached for five minutes, so a list never names a version whose files are not
   there yet.

A release that failed *before* the upload published nothing, and its version
is still free. Delete the tag, fix, and push it again on the fixed commit:

```sh
git push --delete origin v0.4.5
git tag -d v0.4.5
git tag v0.4.5          # on the fixed commit
git push origin v0.4.5
```

### Why not Maven Central

Its free tier caps how much an organisation's releases may weigh in a month,
and one release of the icons is about that much. A bucket of static files has no
such limit, costs nothing to download from, and keeps the library's address
Kontour's own whatever serves it later. What it gives up is Central's
discoverability, and Central's own refusal to replace a version, which the
upload script does instead.

## Setting it up

Once, and shared with [`kontour-labs/tabler`](https://github.com/kontour-labs/tabler),
whose release workflow uses the same bucket and secrets. Organisation secrets on
`kontour-labs` serve both; repository secrets work too.

1. **The bucket.** Cloudflare → R2 → Create bucket, named `kontour-maven`.
   Another name works if the organisation or repository variable `R2_BUCKET`
   says so.
2. **Its domain.** The bucket → Settings → Public access → Custom Domains →
   Connect Domain → `maven.kontour.io`. `kontour.io` is a Cloudflare zone, so the
   record is made for you. Leave the `r2.dev` address disabled: the custom domain
   is the one that is cached at the edge.
3. **Its cache.** `kontour.io` → Caching → Cache Rules → Create rule. Name it
   `maven.kontour.io`. Under *If incoming requests match*, choose *Custom filter
   expression* and set *Hostname* *equals* `maven.kontour.io`. Under *Then*,
   set *Cache eligibility* to *Eligible for cache*, *Edge TTL* to *Use
   cache-control header if present*, and *Browser TTL* to *Respect origin TTL*:
   otherwise the zone's default of four hours replaces the version lists' five
   minutes on the way out. Without it Cloudflare caches only the file
   types on its own list, which has `.jar` and not `.klib` or `.module`. Every
   iOS and web build would then fetch its klibs from R2 itself, at tens of KB/s,
   which is slow enough for Gradle to time out: a 5.7 MB icon klib did in CI.
   The upload sets the headers the rule reads, a year for released files and
   five minutes for the version lists. *Caching → Tiered Cache → Smart Tiered
   Caching* also helps, because it means a file comes from R2 once rather than
   once for each edge location.
4. **A token.** R2 → Manage R2 API Tokens → Create API token, with *Object Read &
   Write*, applied to `kontour-maven` only. Keep the access key ID and the secret
   access key: they are shown once. The account ID is on the R2 overview page.
5. **The secrets.** `kontour-labs` → Settings → Secrets and variables → Actions:
   `R2_ACCOUNT_ID`, `R2_ACCESS_KEY_ID` and `R2_SECRET_ACCESS_KEY`, available to
   `ui` and `tabler`.
6. **Check.** After the first release, in a private window:

   ```sh
   curl -fsS https://maven.kontour.io/io/kontour/ui/maven-metadata.xml
   # A klib, fetched twice: the first says `cf-cache-status: MISS`, the second `HIT`
   curl -sS -o /dev/null -D - https://maven.kontour.io/io/kontour/tabler-icons-outline-iosarm64/3.49.0.1/tabler-icons-outline-iosarm64-3.49.0.1.klib | grep -i cf-cache
   ```

   A real request, not `curl -I`: Cloudflare answers a HEAD with `DYNAMIC`
   whether the file is cached or not, so a HEAD can't tell a cached klib from
   one that isn't. Found 2026-11-10, checking 0.5.5's klibs, which a GET showed
   cached and a HEAD said were not.

The upload is the AWS CLI that GitHub's Ubuntu runners have, pointed at R2's
S3-compatible endpoint. To publish into the folder without uploading, on any
machine and with no secrets: `compose/gradlew -p compose publishAllPublicationsToReleaseRepository`,
then look in `compose/build/release-repo`.

## Before 0.4.5

Releases up to 0.4.4 went to GitHub Packages, which needs a token even to read,
and the icons came from there too. Those versions stay there and are not on
`maven.kontour.io`; [`migrating.md`](../content/migrating.md#044-to-045)
has what an app changes to move.
