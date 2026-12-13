# ELORA
**The Art of Creation.**

ELORA is an ambitious Android 3D creation and design studio. The project is being developed in modular stages, beginning with its Android foundation and expanding toward a capable 3D modelling, scene composition, material, rendering, animation and export workflow.

## Current foundation
- Kotlin and Jetpack Compose
- Premium Obsidian + Emerald interface
- Home, Create, Assets, Projects and Studio navigation
- Create and locally remember project names
- GitHub Actions debug APK workflow

## Planned modules
1. Interactive 3D viewport and camera controls
2. Primitive object creation and transforms
3. Mesh and shape modelling tools
4. Materials, colours and texture library
5. Scene hierarchy, layers and assemblies
6. Lighting, cameras and rendering
7. Timeline and keyframe animation
8. Product design and presentation tools
9. Model and image import/export
10. Project history, recovery and optimisation
11. Optional extensions, sharing and AR capabilities

## Technology
- Kotlin
- Jetpack Compose / Material 3
- Android Gradle Plugin
- Google Filament is planned for the dedicated 3D rendering layer

## Build
The GitHub Actions workflow builds a debug APK on pushes to the main branch and can also be started manually from the Actions tab.

## Development status
This is an early foundation build. The current project list stores project names locally; it does not yet save editable 3D scenes. The 3D viewport, modelling engine, rendering and export features are planned milestones and should not be represented as implemented until they are built and tested.

## Package
com.elora.studio
