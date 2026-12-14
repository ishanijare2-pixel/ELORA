# ELORA
**The Art of Creation.**

ELORA is an Android 3D creation studio built with Kotlin, Jetpack Compose and Google Filament. Its goal is to grow into a practical workspace for creating, editing, presenting and exporting 3D designs.

## Implemented
- Premium Obsidian + Emerald interface
- Home, Create, Assets, Projects and Studio navigation
- Locally remembered project names
- Filament-powered interactive 3D viewport with orbit / pan / zoom touch handling
- Procedural primitive library: cube, sphere, cylinder, cone and plane
- Multi-object scene generation with separate scene nodes and material assignments
- Scene hierarchy strip for selecting objects
- Add, duplicate, rename and delete scene objects
- Per-object X/Y/Z movement controls
- Per-object X/Y/Z rotation controls using GLB quaternion transforms
- Independent X/Y/Z scaling controls
- Reset transforms for the selected object
- Five material colour presets: Emerald, Ivory, Ocean, Rose and Gold
- Reset scene action
- GitHub Actions debug APK workflow

## Next development milestones
1. Persistent scene files, autosave and undo/redo
2. Scene hierarchy panel with grouping and ordering
3. Editable material properties and texture support
4. Import and export workflows for supported 3D formats
5. Lighting, camera controls and rendering presets
6. Animation timeline and keyframes
7. Product presentation tools and advanced viewport options
8. Performance, accessibility, onboarding and release packaging

## Technology
- Kotlin
- Jetpack Compose / Material 3
- Android Gradle Plugin
- Google Filament 1.56.0

## Build
GitHub Actions builds a debug APK on pushes to the main branch and can also be started manually from the Actions tab.

## Development status
The editor code now generates a GLB scene containing multiple primitive objects, with per-object scene nodes and material assignments. The scene hierarchy, selection, add, duplicate, rename, delete, independent XYZ move / rotate / scale controls, and material presets are implemented in code. Project names are stored locally, but editable 3D scene data is not yet saved between sessions. Direct-manipulation transform gizmos, persistent scenes, texture editing, import/export, animation and final rendering workflows remain future milestones.

Do not market roadmap items as completed until they have been implemented and tested.

## Package
com.elora.studio
