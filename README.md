# Jaden's Nether Expansion Null Possession Fix

A server-side companion patch for **Jaden's Nether Expansion** that fixes the
"Saving entity NBT" server crash caused by a null `PossessionOf` value on gargoyle-converted
possessed mobs.

| | |
| --- | --- |
| **Mod id** | `netherexpnullfix` |
| **Version** | 1.0.4 |
| **Artifact** | `netherexpnullfix-1.21.1-1.0.4.jar` |
| **Minecraft** | 1.21.1 |
| **Loader** | NeoForge 21.1.x |
| **Host mod** | Jaden's Nether Expansion 2.4.0–2.4.1 (required dependency, never bundled) |
| **Side** | Server-side — clients never need this jar |
| **License** | LGPL-3.0-or-later |

## The crash

JNE's `Apparition$PossessGargoyleStatueGoal` converts an apparition into a possessed mob and
explicitly calls:

```java
((PossessedMob) convertTo).setPossessionOf((String) null);
```

`PossessedMob.addAdditionalSaveData` then calls
`CompoundTag.putString("PossessionOf", null)`. Minecraft 1.21.1 rejects null string values in
`StringTag.valueOf`, producing the server crash reported as `Saving entity NBT`.

Time Vortex is the **triggering save path** (`BotiViews.look`), not the owner of the invalid
value.

## What the fix does

`PossessedMobSaveMixin`:

- Wraps JNE's single `PossessionOf` `CompoundTag.putString` call with MixinExtras
  (`@WrapOperation`, so other compatible wrappers on the same call site can compose).
- Omits only a null `PossessionOf` write.
- Writes the namespaced `vonix_null_possession` boolean marker alongside the save.
- Restores the null possession value after load and consumes the marker.
- Preserves an explicitly supplied `PossessionOf` value even if a marker is also present.
- Passes all non-null possession values and other NBT writes through the original operation
  unchanged.

This preserves JNE's intended `doExorcism()` behaviour for gargoyle-created vessels: a null
possession is discarded rather than converted to a skeleton.

No entity AI, Time Vortex behaviour, or other NBT field is changed.

## The JNE config flag does not fix this

JNE 2.4.1 exposes `entitySettings.apparitionsCanPossessGargoyles`, but its 2.4.1 `Apparition`
code does not read that value before registering or using gargoyle goals. Setting it to
`false` is therefore not a sufficient fix for this build; the NBT guard is still required.

## Install

1. Stop the server and make a verified backup of the world and `mods/` directory.
2. Copy `netherexpnullfix-1.21.1-1.0.4.jar` into the server's `mods/` directory.
3. Keep JNE installed; do not edit or replace the JNE jar.
4. Start the server and verify the log contains:

   ```
   active for Jaden's Nether Expansion 2.4.0-2.4.1: null PossessionOf NBT is guarded
   ```

The patch is safe to install before restarting the world. It repairs the save path for the
existing null `netherexp:vessel`; no entity deletion is required. If the server must be
recovered without installing the patch, back up first and remove the affected entity at the
coordinates in the crash report, with an exact, dimension-scoped command.

## Verification

The pinned build was compiled with Java 21 and run in a disposable NeoForge 21.1.267 server
containing the exact JNE 2.4.1, Elysium API 2.0.1, and Lodestone 1.8.2 jars. The opt-in
runtime gate created a real `netherexp:vessel`, set `PossessionOf` to null, called the real
`saveWithoutId` path, loaded it again, and returned:

```
PASS: null PossessionOf saves without NPE, restores as null, and preserves explicit/non-null values
```

## Compatibility pin

- Minecraft `1.21.1`
- NeoForge `21.1.268` (loader range `[21.1.0,21.2)`; supports the NeoForge 21.1.x line)
- MixinExtras `0.5.5`, supplied by NeoForge at runtime; the build compiles against that exact
  bundled API
- Jaden's Nether Expansion `2.4.0–2.4.1` — declared as a required dependency; the build refuses
  an unrecognised JNE jar

## Build

Point `netherexp_jar` in `gradle.properties` at your inspected copy of
`Jadens-Nether-Expansion-2.4.0.jar` or `Jadens-Nether-Expansion-2.4.1.jar` (the build refuses
an unrecognised jar):

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
PATH=/usr/lib/jvm/java-21-openjdk-amd64/bin:$PATH \
./gradlew clean build --no-daemon
```

## License

LGPL-3.0-or-later. Jaden's Nether Expansion is never bundled, shaded, modified, or
redistributed here.
