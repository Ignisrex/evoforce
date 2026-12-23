# Evoforce world rendering

This roadmap follows the [strike visual work](EvoForce_Visual_Architecture.md). Review each phase before proceeding. The initial goal is to share mesh submission between environment and combat while retaining deliberate draw order for transparent effects and overlays.

## Implementation phases

| Phase | Deliverable | Verification |
| --- | --- | --- |
| 1. Spatial foundations | World anchors, perspective projection, preview guides and a baseline | Verify the full board in both directions and preserve the existing battle appearance. |
| 2. Mesh rendering | Shared static and dynamic geometry, transform, material and render state handling | Draw independent instances of shared geometry and restore state between draws. |
| 3. Passes and depth | Integrate environment and combat submissions with depth, MSAA and bloom | Verify opaque occlusion, transparency, resizing and intentional overlays. |
| 4. Beam prototype | Two real cylinders, solid core and rotating masked shell | Validate the cast origin, facing, radius, UV density and varying reach. |
| 5. Characters | Depth-aware textured billboards with transparent cutouts | Preserve sprite proportions, poses, shadows, flashes and fades. Check opaque silhouettes against props. |
| 6. Particles | Dynamic batches of perspective billboards with depth testing | Check emitters moving across silhouettes, animation, stretching, sorting and throughput. |
| 7. Blender and environment | Reuse GLB loading and exercise shared materials with an environment mesh | Verify units, axes, UVs, resource lifetime and appearance. |
| 8. Consolidation | Retire superseded paths and review remaining special cases | Document why each retained backend or adapter is still needed. |
| 9. Stabilization | Profile, compare visuals and exercise repeated launches and battles | Compare comparable runs and review representative scenes with bloom and MSAA. |

## Phase 1 as built

The existing grid remains authoritative. A column advances along +X, height rises along +Y, and increasing row moves along -Z. +Z points toward the camera side. A tile is 1.375 world units wide and 1.25 deep. Use `Battlefield.panelFloorWidth()` and `panelFloorDepth()` rather than embedding these dimensions in new effects. The existing Blender conversion maps (x, y, z) to (x, z, -y). For a future beam, local +X runs from origin to endpoint, and rotation around X spins the shell.

`CombatSpace` in the render package fills a caller-owned Vector3. Visual columns and rows may be fractional during movement. Facing is -1 or +1. The helpers do not clamp coordinates, inspect sprites or query combat state. A creature's authored pose should aim at the shared casting point. Animation, shake and transparent texture padding do not change it.

| Anchor | Forward offset | Height | Use |
| --- | ---: | ---: | --- |
| tileCenter | 0 | 0 | Footprint and ground effects |
| bodyCenter | 0 | 0.45 | Representative body point |
| castOrigin | 0.40 | 0.55 | Common launch point for beams and projectiles |

Both offsets use floor tile width. These are initial visual calibration values. Collision, targeting and current runtime origins remain unchanged.

Project elevated positions through `RenderContext.project(x, y, z, out)`. The perspective camera produces bottom-left logical viewport coordinates before letterboxing. Never add the old billboard height correction to this result. Existing floor projection uses the same path with zero elevation. UI-only contexts have no perspective camera and reject elevated world projection.

Run `.\gradlew.bat lwjgl3:vfxPreview` and press **A**. White marks show tile centers. Lavender marks show body centers. Amber marks show cast origins on both actors. The footer reports the casting actor's launch position in world units. The corner axes show positive X, Y and Z. Use Left and Right under Placement, change rows and select Miss to check separate actor positions. Toggle Actors off to isolate the guide. The preview is static apart from the cast and independent of combat movement.

## Pre-migration measurements

Measured on commit `5002522` with `.\gradlew.bat lwjgl3:clawRenderCheck` on NVIDIA GeForce RTX 4080, OpenGL 4.6. The desktop benchmark renders the first two-cast Flame Claw scene at contact with bloom, 1280 x 720, seed 42, MSAA off. It alternates the two backends for 30 warmup and 100 measured frames each. Times include the render call and GPU completion via glFinish. Counts are per-frame integer averages and bytes measure allocations on the calling thread.

| Path | Median ms | p95 ms | Draws | Sprite flushes | Shader binds | Bytes/frame |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| SpriteBatch reference | 3.965 | 5.575 | 100 | 19 | 40 | 5934 |
| Ribbon mesh | 3.932 | 5.408 | 100 | 17 | 40 | 5707 |

The mesh run had two batch-to-mesh round trips per frame. This is a single local workload. Recheck on the same hardware and settings before drawing performance conclusions. The preview UI is outside the measurement.

## Consolidation checklist

- Phase 3 must address the color-only MSAA resolve and depth clear in PlayState before sharing world depth. Keep overlays intentional.
- Phases 5 and 6 should replace manual sprite and particle height scaling, velocity projection and redundant floor inversions where all callers have migrated. Retain UI and overworld mappings still in use.
- Phase 8 should review RibbonMesh, RibbonMaterial, BillboardRibbon, RibbonPlacement, SkillShaders and the legacy SpriteBatch comparison path. Preserve curve sampling for attached layers and wakes. Retire BeamQuad only once its consumers have moved.
- Review environment-specific draw code and ownership against the shared renderer. Preserve specialized lighting and shadow work where needed. Remove temporary pass adapters and obsolete switches after validating replacements.
