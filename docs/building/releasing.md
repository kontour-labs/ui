# Releasing

A release is a tag, and one tag is a release of both libraries. Push `v0.6.0` and CI
tests what has not been tested for that tree, then:

1. publishes `io.kontour:ui`, `io.kontour:ui-nav3`, `io.kontour:ui-charts` and
   `io.kontour:haptics` at `0.6.0` to Kontour's Maven repository,
   **`https://maven.kontour.io`**;
2. hands `@kontour-labs/haptics`, `ui`, `ui-charts` and `ui-kit` at `0.6.0` to npm, where
   they **wait for you to [approve them](#approving-it-on-npm)**.

The documentation is [`kontour-labs/docs`](https://github.com/kontour-labs/docs), and is
moved to the new version there once both are out.

```sh
git tag v0.6.0
git push origin v0.6.0
```

Nothing else publishes. Maven goes first and npm waits for it, and neither runs unless
both libraries' tests have passed: half a release can't be taken back.

| Tag | Maven | npm |
|---|---|---|
| `v0.6.0` | Yes | Yes, as `latest` |
| `v0.6.0-alpha.1` | No | Yes, as `next`, which only an app that asks for it gets |
| `v0.5.20` | Yes | No: those are Compose's own |

Before tagging:

1. The changelog's `## Unreleased` becomes `## 0.4.5 — <date>`, with a
   paragraph under it saying what the release is mostly about and a fresh
   empty `## Unreleased` above it, and [`migrating.md`](../content/migrating.md)
   has a section for every break in it. The README installs the new Compose
   version: it names the last release, so it moves in the release's own
   commit and not before.
2. `compose/gradlew -p compose :ui:coordinate -Pkontour.version=0.4.5` shows what the tag will
   publish; without the property it is the snapshot an untagged build is.
3. The API dumps are current: `compose/gradlew -p compose checkKotlinAbi`.
4. Nothing is pending in the parity manifest:
   `python3 docs/checks/check-parity.py --release`. CI asks too, before it publishes.

The version rule — a tag, `-Pkontour.version`, or a snapshot — and the reasons
for it are in [`compose/buildSrc/src/main/kotlin/KontourPublishing.kt`](../../compose/buildSrc/src/main/kotlin/KontourPublishing.kt).
What CI runs for a tag, and what it skips because `main` already ran it, is in
[`testing.md`](testing.md#what-ci-actually-runs-and-what-it-does-not-run-twice).

## npm

The version is the tag's here too. The `package.json` files say `0.6.0-alpha.0` and
always will, because [`svelte/scripts/release.mjs`](../../svelte/scripts/release.mjs)
writes the real one into copies, in `svelte/release/`:

```sh
cd svelte
npm run build -w @kontour-labs/haptics -w @kontour-labs/ui -w @kontour-labs/ui-charts -w @kontour-labs/ui-kit
node scripts/release.mjs stage 0.6.0              # what npm would get, in release/
node scripts/try-release.mjs                      # a new app, with those installed
node scripts/release.mjs publish 0.6.0 --dry-run  # what publishing would do
```

`try-release.mjs` is what stands between a file missing from a package and a reader.
Everything else runs inside the repository, where the file is still on the disk.

The packages are pinned to each other. `ui-charts` and `ui-kit` use `ui`'s internals, so
each asks for exactly its own version, as a peer: the app has one `ui`, and npm refuses a
mixture. Two copies would be two themes, and neither would find the other's.

**A run that failed part of the way** is run again: *Re-run failed jobs*. A package that
is out is left as it is, and the rest go. One still waiting to be approved is refused,
because CI can't ask npm what is waiting: the job fails and names it, having sent the
others. npm never replaces a version, nor lets one be used again, so a release that went
out wrong is fixed forward.

### Approving it on npm

CI can only stage a release. Nobody can install it until an owner of `kontour-labs`
approves it with two-factor authentication, so somebody who got into the workflow or one
of its actions still couldn't publish.

On npmjs.com, *Staged Packages* has all four. Approve them together if it offers to, and
otherwise in the order they need each other: `haptics`, `ui`, `ui-charts`, `ui-kit`. In a
terminal it is `npm stage list`, then `npm stage approve <id>` for each. `npm stage reject`
turns one down.

They take a minute or two to appear after that. Until all four have, an app that asks for
the new `ui-kit` may be told there is no such `ui`.

### Setting npm up

CI has no npm token. npm trusts the workflow itself, which it calls a trusted publisher.
**That can only be set on a package that exists**, so the first version of each goes up
by hand, once, from the account that owns `kontour-labs`. The four here went up as
`0.6.0-alpha.1` on 24 December 2026, so this is for a fifth:

1. `npm login`, with two-factor authentication on the account.
2. Build, stage and try an alpha as above, then `node scripts/release.mjs publish 0.6.0-alpha.1`,
   and approve it. npm shows a `0.0.0-stage` of its own making until then.
3. On npmjs.com: the package → Settings → Trusted publishing → GitHub Actions. The
   organisation is `kontour-labs`, the repository `ui`, and the workflow `ci.yml`. Leave
   the environment empty, and both of the *Allowed actions* unticked: staging is always
   allowed. npm doesn't check any of it until a release, which then fails with `ENEEDAUTH`.
   **A new one has to be used within two days or it expires**, so do this just before a tag.
4. On the same page, set *Publishing access* to require two-factor authentication and
   disallow tokens. The trusted publisher isn't affected.
5. The next alpha's tag is the test of it.

## The repository

`maven.kontour.io` is an R2 bucket, public through its custom domain, holding
nothing but files laid out the way Maven lays them out — the same bucket
serves `kontour-labs/tabler`'s icons. An app reads it with no token, and it
is the only place Gradle is told to look for `io.kontour`
([installing](https://docs.kontour.io/ui/compose)).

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
