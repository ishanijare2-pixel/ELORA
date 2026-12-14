# ELORA
**The Art of Creation.**

ELORA is an Android 3D creation studio built with Kotlin, Jetpack Compose and Google Filament. Its goal is to grow into a practical workspace for creating, editing, presenting and exporting 3D designs.

## Implemented foundation
- Premium Obsidian + Emerald interface
- Home, Create, Assets, Projects and Studio navigation
- Locally remembered project names
- Filament-powered interactive 3D viewport
- Orbit / pan / zoom interaction through the viewport
- Procedural primitive library: cube, sphere, cylinder, cone and plane
- Uniform scale controls for the active primitive
- Five material colour presets: Emerald, Ivory, Ocean, Rose and Gold
- GitHub Actions debug APK workflow

## Development roadmap
1. Multi-object scenes, object selection and duplication
2. Move and rotate transforms, plus per-axis scaling
3. Scene hierarchy, groups and layers
4. Editable material properties and texture support
5. Persistent scene files, autosave and undo/redo
6. Import and export workflows for supported 3D formats
7. Lighting, camera controls and rendering presets
8. Animation timeline and keyframes
9. Product presentation tools and advanced viewport options
10. Performance, accessibility, onboarding and release packaging

## Technology
- Kotlin
- Jetpack Compose / Material 3
- Android Gradle Plugin
- Google Filament 1.56.0

## Build
GitHub Actions builds a debug APK on pushes to the main branch and can also be started manually from the Actions tab.

## Development status
This is an actively developed early-stage studio. The current editor displays one procedural primitive at a time and provides uniform scaling and material colour presets. Project names are stored locally, but editable 3D scenes are not yet persisted. Multi-object editing, full transform gizmos, texture editing, import/export, animation and final rendering workflows remain future milestones.

Do not market roadmap items as completed until they have been implemented and tested.

## Package
com.elora.studio
