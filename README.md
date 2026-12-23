# ASHEN CROWN

**Dark medieval isometric pixel-art action RPG for Android.** Built as a native Android game with a custom Java 2D rendering/game loop (no Unity, Unreal, Godot, web wrapper, or external game engine).

## Current build

This repository is the first playable foundation, not a finished commercial game. The initial vertical slice includes:
- Isometric tile rendering and a compact ruined-continent region.
- Touch joystick, attack, dodge, block, and interaction controls.
- Eight starting classes: Knight, Barbarian, Assassin, Archer, Mage, Paladin, Dark Knight, and Lancer.
- Real-time stamina-based combat, simple enemy AI, XP/levels, coins, bonfires, a shrine, death drops, and local save data.
- GitHub Actions debug APK build.

## Build
Requires JDK 17, Android Gradle Plugin 8.7.3, and Gradle 8.9.

```bash
gradle assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

Push to `main` or run **Android APK** manually in GitHub Actions to build and upload the `ashen-crown-debug-apk` artifact.

## Controls
- Left virtual stick: move.
- ATTACK: light melee attack.
- DODGE: short evasive step (stamina cost).
- HOLD: block (stamina drains while absorbing hits).
- USE: interact with nearby bonfires, shrines, and dropped coins.
- SKILL: reserved for the next combat iteration.

## Project direction
A war-ravaged medieval continent. Magic is rare and feared. The game focuses on small, dense regions rather than a huge empty world. Rest points are bonfires and ancient shrines; death drops carried coins at the death location.

## Roadmap
1. Expand combat feedback, enemy archetypes, hitboxes, and animations.
2. Replace procedural placeholder art with original pixel-art sprite sheets and environment tiles.
3. Add equipment, inventory, skill trees, quests, NPC dialogue, bosses, and region transitions.
4. Add audio, accessibility, performance profiles, and physical-device testing.
