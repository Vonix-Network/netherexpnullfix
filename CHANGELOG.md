# Changelog

All notable changes to this project are documented here. Format follows Keep a Changelog; this
project uses semantic versioning.

## [Unreleased]

### Fixed

- Release artifact version is synchronized with its tag after the superseded `v1.0.3` release
  accidentally reused the `1.0.2` artifact name.

- NeoForge compatibility now covers the full 21.1.x line with `[21.1.0,21.2)` while building
  against NeoForge `21.1.268`.
- Jaden's Nether Expansion compatibility now covers stable `2.4.0` and `2.4.1`; the audited
  `PossessedMob` save call and `setPossessionOf(String)` descriptor are identical in both jars.
- Server-only compatibility metadata now uses `IGNORE_SERVER_VERSION`, so clients are not asked
  to install this companion patch.

### Added

- Tag-triggered GitHub Actions release workflow (`.github/workflows/release.yml`): builds the jar on JDK 21 and publishes the GitHub release with SHA-256 checksums. No code changes.

### Fixed

- Gradle wrapper network timeout raised from 10s to 120s: the default 10s timeout aborts the Gradle distribution download on slow connections, which failed the first v1.0.0 release build.
Builds no longer require a local server-pack path: the pinned host jar is downloaded from Modrinth and hash-verified when no local jar is provided, so GitHub Actions can build the release. The local jar override still wins when present.


## [1.0.0] - 2026-11-22

### Added

- `PossessedMobSaveMixin`: a MixinExtras `@WrapOperation` around Jaden's Nether Expansion 2.4.1's
  single `PossessionOf` `CompoundTag.putString` call in `PossessedMob.addAdditionalSaveData`.
  A null possession value is omitted from the entity NBT instead of reaching
  `StringTag.valueOf(null)`, which crashes the server during "Saving entity NBT".
- A namespaced `vonix_null_possession` boolean marker written alongside the guarded save and
  consumed on load, so the null possession is restored exactly as JNE intended.
- Explicitly supplied non-null `PossessionOf` values are preserved even when a marker is present;
  all other NBT writes pass through the original operation unchanged.

### Behaviour

- Gargoyle-created `netherexp:vessel` entities save and load without the NPE.
- JNE's intended `doExorcism()` behaviour for null-possession vessels is preserved: a restored null
  possession is still discarded on exorcism rather than converted to a skeleton.
- No entity AI, Time Vortex behaviour, or other NBT field is changed.

### Compatibility

- Minecraft `1.21.1`, NeoForge `21.1.267` (declared `[21.1.267,21.1.268)`), MixinExtras `0.5.5`
  supplied by NeoForge, Jaden's Nether Expansion `2.4.1` (required dependency).
- Verification: deterministic runtime gate in a disposable NeoForge 21.1.267 server with the exact
  JNE 2.4.1, Elysium API 2.0.1, and Lodestone 1.8.2 jars — null `PossessionOf` saves without NPE,
  restores as null, and preserves explicit/non-null values.
- Nothing is deployed or published by this release record.
