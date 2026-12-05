# Verified builds

Rollback points: builds that were distributed to players, with the exact commit and checksums.
If a new build breaks something, roll back to the last entry here.

How to roll back:

1. **You have the saved jars** — verify the SHA-256 (`certutil -hashfile <file> SHA256` on Windows) and drop them into `mods`.

2. **No jar available** — build from the commit:

```
git checkout <commit>
cd sable && ./gradlew :forge:build :forge:publishToMavenLocal :common:publishToMavenLocal
cd ../aeronautics && ./gradlew :forge:build
```

   Sable builds first: Aeronautics compiles against it from mavenLocal.

---

## 2026-10-06 — `a3b97f0`

| File | Size, bytes | SHA-256 |
|---|---|---|
| `sable-forge-2.0.5-forge-1.20.1.jar` | 10 718 367 | `bf087bdd63037020837527cc63217e6293f3b510ad5ca0f472a82fbf250e37ee` |
| `aeronautics-forge-1.3.1-forge-1.20.1.jar` | 33 086 700 | `3797345efe205177275a66d9ba7d3f4ca9b0ca622f97881d50659862403fa65e` |

Aeronautics at this point was built from `cb8c843` (Aeronautics did not change after that).

**What's in this over the original snapshot**

- Sable: ticker redirect contact without `IBE.super` (`fff4e8d`); Veil shim with `iris()` and `IrisCompat` via Oculus (`3beef15`, `a1117d4`); Radium compatibility — `getFeetBlockState` via `@WrapMethod` (`febd4bc`), plot chunks from `getChunk` (`a3b97f0`).
- Aeronautics: suppression of JEI logs for 15.20 and 15.56 without crashing (`29cf2e0`, `6a83a8b`); advancement conditions in 1.20.1 format (`8d09679`); local player edits — ray trace exit point of the physics staff, shaders, record tag, 1.21 schematic compatibility (`cb8c843`).

**How it was verified**

- Both builds compile; all Aeronautics references to the Veil shim resolve in Sable.
- Aeronautics matches the player's working local build in all files except the intended JEI fix.
- Tested on real Mixin 0.8.5 (Forge 1.20.1): JEI mixins on 15.20/15.56; all Sable mixins together with Radium 0.12.4 on 23 shared classes.
- In game: earlier builds ran for players. The two Radium fixes (`febd4bc`, `a3b97f0`) were tested on the stand only.

**Known incompatibilities**

- WarDance 3.0: both mods `@Redirect` `Entity#collide` in `Entity#move`; Sable's redirect is skipped and the game crashes on startup.
