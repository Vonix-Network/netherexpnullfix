# Jaden's Nether Expansion null-possession fix

Server-side NeoForge 1.21.1 companion patch for **Jaden's Nether Expansion 2.4.1**.

## Why this exists

JNE's `Apparition$PossessGargoyleStatueGoal` converts an apparition into a possessed mob and explicitly calls:

```java
((PossessedMob) convertTo).setPossessionOf((String) null);
```

`PossessedMob.addAdditionalSaveData` then calls `CompoundTag.putString("PossessionOf", null)`. Minecraft 1.21.1 rejects null string values in `StringTag.valueOf`, producing the server crash reported as `Saving entity NBT`.

Time Vortex is the **triggering save path** (`BotiViews.look`), not the owner of the invalid value.

## Patch behavior

`PossessedMobSaveMixin`:

- wraps JNE's single `PossessionOf` `CompoundTag.putString` call with MixinExtras;
- omits only a null `PossessionOf` write;
- writes the namespaced `vonix_null_possession` boolean marker;
- restores the null possession value after load and consumes the marker;
- preserves an explicitly supplied `PossessionOf` value even if a marker is also present;
- passes all non-null possession values and other NBT writes through the original operation unchanged.

Using `@WrapOperation` instead of a hard redirect allows other compatible wrappers on the same
call site to compose. NeoForge 21.1.267 supplies MixinExtras 0.5.5 at runtime; the build compiles
against that exact bundled API.

This preserves JNE's intended `doExorcism()` behavior for gargoyle-created vessels: a null possession is discarded rather than converted to a skeleton.

## Compatibility pin

- Minecraft `1.21.1`
- NeoForge `21.1.267` (loader range `[21.1.267,21.1.268)`)
- MixinExtras `0.5.5` supplied by NeoForge
- Jaden's Nether Expansion `2.4.1`

The build refuses an unrecognised JNE jar and the mod declares JNE `2.4.1` as a required dependency.

## Install on a server

1. Stop the server and make a verified backup of the world and `mods/` directory.
2. Copy `netherexpnullfix-1.21.1-1.0.0.jar` into the server's `mods/` directory.
3. Keep JNE installed; do not edit or replace the JNE jar.
4. Start the server and verify the log contains:

   `active for Jaden's Nether Expansion 2.4.1: null PossessionOf NBT is guarded`

The patch is safe to install before restarting the world. It repairs the save path for the existing null `netherexp:vessel`; no entity deletion is required. If the server must be recovered without installing the patch, back up first and remove the affected entity at the coordinates in the crash report, with an exact, dimension-scoped command.

## The JNE config flag

JNE 2.4.1 exposes `entitySettings.apparitionsCanPossessGargoyles` / `apparitionsCanPossessGargoyles`, but its 2.4.1 `Apparition` code does not read that value before registering or using gargoyle goals. Setting it to `false` is therefore not a sufficient fix for this build; the NBT guard is still required.

## Verification

The pinned build was compiled with Java 21 and run in a disposable NeoForge 21.1.267 server containing the exact JNE 2.4.1, Elysium API 2.0.1, and Lodestone 1.8.2 jars. The opt-in runtime gate created a real `netherexp:vessel`, set `PossessionOf` to null, called the real `saveWithoutId` path, loaded it again, and returned:

`PASS: null PossessionOf saves without NPE, restores as null, and preserves explicit/non-null values`

Build command (point `netherexp_jar` in `gradle.properties` at your inspected copy of
`Jadens-Nether-Expansion-2.4.1.jar`; the build refuses an unrecognised jar):

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 \
PATH=/usr/lib/jvm/java-21-openjdk-amd64/bin:$PATH \
./gradlew clean build --no-daemon
```
