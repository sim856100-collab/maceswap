# Atlantis MeetUp

Fabric mod for **Minecraft Java 1.21.11**.

## Current project status

This is the first project scaffold. It registers the Atlantis MeetUp creative tab and six original relic items:

- Ветреная булава / Wind Mace
- Ледяной клинок / Ice Blade
- Грозовой топор / Storm Axe
- Теневой кинжал / Shadow Dagger
- Посох лавы / Lava Staff
- Кристальный лук / Crystal Bow

The relics are available from the creative tab. Their custom abilities, rarity presentation, and solo/duo match flow are the next development steps.

## Build

Requires Java 21 and Gradle 8.14 or newer.

```bash
gradle build
```

The remapped mod JAR is created in `build/libs/`.

## GitHub Actions

Every push to the project branch runs the build and uploads the JAR as a workflow artifact.
