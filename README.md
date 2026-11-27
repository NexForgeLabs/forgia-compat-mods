# Forgia Compatibility Mods

Standalone NeoForge compatibility & optimization mods for [NexForgeLabs/Forgia](https://github.com/NexForgeLabs/Forgia) (Minecraft 1.21.1).

These mods keep Forgia's core **mod-agnostic** by adapting third-party mods externally via Mixins, concurrency wrappers, `RegionAdapterApi`, and `regionThreadingDeclarations`.

## Modules

| Module | Target | Purpose |
|---|---|---|
| `forgia-compat` | General | Core compatibility bridge & declarations |
| `forgia-entity-safety` | General | Declaration-only `regionThreadingDeclarations` safety rules |
| `forgia-create-parallel-compat` | Create 6.0.10 | Concurrent belt/kinetic/logistics Mixins & `/gantryprobe` |
| `forgia-cataclysm-compat` | L_Ender's Cataclysm | Thread-safe `CMWorldData` cache |
| `forgia-lootr-compat` | Lootr | Thread-safe `NewTickingData` concurrency protection |
| `forgia-redstonelink-compat` | Create Redstone Link GUI | Frequency payload guard |
| `forgia-simulated-compat` | Simulated / Sable / Create | Concurrency & isolation compatibility |
| `forgia-tacz-compat` | TaCZ | Thread-safe `SyncedEntityData` |
| `forgia-villager-ai-opt` | Brainlayers / TealLib / ByePregen / AdorableHamsterPets | Tick & villager AI optimizations |

## Building

Each module provides a `build.sh` (or `build.py` for `forgia-entity-safety`) that compiles against an installed Forgia server and the target mod jar(s) without network access:

```bash
export JAVA_HOME=/path/to/jdk-21
export FORGIA_INSTALL_DIR=/path/to/forgia-server

cd forgia-compat
./build.sh "$FORGIA_INSTALL_DIR"
```

For modules targeting third-party mods, pass the target mod jar path(s) as arguments or via environment variables (run `./build.sh` without arguments to print exact usage).
