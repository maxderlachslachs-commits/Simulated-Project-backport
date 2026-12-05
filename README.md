# create-aeronautics-forge-backport

Backport of Sable + Create Aeronautics from Minecraft 1.21.1 / NeoForge to Forge 1.20.1.

Private repository — a personal source archive. See the "Licenses" section: part of the content must not be redistributed.

## Structure

| Folder | What it is | Build artifact |
| --- | --- | --- |
| `sable/` | Physics engine (Rust/Rapier via a native library), sub-levels, networking | `sable-forge-2.0.5-forge-1.20.1.jar` |
| `aeronautics/` | Create Aeronautics + Simulated + Offroad (three mod IDs in one jar) | `aeronautics-forge-1.3.1-forge-1.20.1.jar` |
| `ragdoll/` | Player and mob ragdoll module | `sable-player-ragdoll-forge-0.7.5-forge-1.20.1.jar` |
| `cbc-compat/` | Create Big Cannons compatibility with Sable/Simulated (addon) | `cbc-sable-compat-forge-1.0.0-forge-1.20.1.jar` |

Each folder is a standalone Gradle project (Architectury Loom). To build:

```bash
cd sable && ./gradlew :forge:build
```

The finished jar appears in `<module>/forge/build/libs/`.

## Versions

- Minecraft 1.20.1, Forge 47.4.x
- Mixin 0.8.5 + MixinExtras
- Create 6.0.8, Flywheel 1.0.5, Ponder
- Sinytra Connector + Forgified Fabric API (required for Create 6 on 1.20.1)

Upstream the backport was made from: Sable 2.0.5 and Aeronautics 1.3.1 for 1.21.1 / NeoForge.

## Licenses

The repository's content is not uniform in licensing:

- `sable/` — PolyForm Shield License 1.0.0. Public distribution of the backport is not intended.
- `aeronautics/` — code under MIT (The Simulated Team / The Creators of Aeronautics), but everything under `*/src/main/resources/assets/` is All Rights Reserved.
- `ragdoll/` — All Rights Reserved, do not redistribute.

The original license files and headers are preserved inside the modules and were not modified. Keep the repository private.
