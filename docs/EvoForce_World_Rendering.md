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
| castOrigin | 0.40 | 0.55 | Default launch guide |
| beamOrigin | 0.68 | 0.66 | Beam charge, stream and trail origin |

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

## Phase 2 as built

The new renderer runs in the desktop verification scene. Phase 3 will choose its place in the live passes. Keep pass ownership of the camera, viewport, target, clears, ordering and resolve. Reuse one renderer on the render thread. Each call submits triangles immediately.

```java
try (var draws = renderer.begin(camera.combined, batch)) {
    draws.draw(mesh, material, world);
    draws.draw(mesh, otherMaterial, otherWorld);
}
```

- **Geometry** uses libGDX Mesh with a caller-owned Matrix4 per instance. Static indexed meshes and dynamic buffers share the draw path. The range overload measures offsets and counts in indices when an index buffer exists, otherwise vertices. Upload dynamic changes through Mesh before drawing. No particle batching or GPU instancing is implied.
- **Materials** borrow a compiled ShaderProgram and declare a MeshState. Active float or vector attributes match the supplied mesh by alias and component count. Every program needs vec3 a_position and mat4 u_projView and u_world. Material callbacks set their own uniforms and may bind a 2D texture on unit zero. Leave other GL state to the renderer. The supplied unlit textured shader multiplies the sampled RGBA by a tint. Premultiplied blending requires premultiplied shader output.
- **State** supports opaque, straight alpha, premultiplied and additive draws. Depth testing uses LEQUAL. Depth writes require testing. Front and back culling use counterclockwise front faces. Use rotation when reversing the cylinder to preserve winding. Transparent geometry generally tests depth without writing it and requires caller-controlled ordering.
- **Handoff** flushes a drawing SpriteBatch before saving GL state. No sprite or external GL draws may interleave until the group closes. Closing restores the saved program, texture unit and binding, buffer bindings, blend, depth and culling state, including on rejected input. A group does not own or dispose GPU resources. Dispose meshes, textures and shaders once in their resource owner. Group adjacent mesh submissions to amortize state queries. Profile handoff costs before adopting per-object groups.
- **Cylinder** is an open tube along local +X from 0 to 1, with unit radius, outward normals, U along its axis and V around the circumference. Its duplicated seam vertices carry distinct V endpoints. Scale X by length, Y and Z by radius. A capped cylinder or a second shell can be added when a visual requires it.

Run `.\gradlew.bat core:test lwjgl3:shaderCheck lwjgl3:meshRenderCheck`. The hidden test renders a depth-backed framebuffer with both orthographic and perspective cameras. It checks pixel values, resource release and state restoration. Inspect `lwjgl3/build/mesh-check/probes.png` for the orthographic test pattern.

## Phase 3 as built

PlayState owns the scene target and pass boundaries in battle and VFX Preview. The cave, arena decor and panel surfaces retain their specialized draws. Their depth attachment stays bound while WorldRenderer draws queued meshes with the same camera. Environment and combat producers can submit to the same queue. Submit before the mesh flush and keep borrowed resources and matrices stable until it finishes. Submission callbacks run outside SpriteBatch.

1. Submit a reusable `WorldRenderer.WorldMesh` with a mesh, material and model matrix. Solid draws write depth. Cutouts share this pass using a positive alpha cutoff in `MeshMaterial.textured`. Discarded pixels leave the background depth intact.
2. Blended draws test depth without writing. They sort far to near along the camera direction using the model origin, preserving submission order for ties. This handles separate objects. Intersecting transparent surfaces and long meshes with origins at one end may need explicit ordering in future.
3. Resolve color only. Disable depth testing for warnings and existing ground, billboard and overlay sprites, then apply bloom to the combined frame. Characters and particles still draw over meshes until their respective migrations.

Run `./gradlew lwjgl3:vfxPreview -PvfxCheck` to check arena occlusion, cutout depth, blend order, overlay state and queue clearing at two sizes across available MSAA modes. The probes read scene color before bloom. The preview also exercises final presentation and strike replay.

## Phase 4 as built

Ice Beam is the first world mesh skill. Battle and replay call `SkillVisual.submit`. The default queues the existing sprite adapter. Ice Beam submits two reusable WorldMesh instances sharing the session cylinder and a shader owned by SkillShaders. Per-cast matrices and material bindings stay independent.

- BeamMotion samples active progress using the frame count and interpolates between ticks. It uses the cast tile and facing from the beam span. No hand socket or target tracking is involved. Empty spans draw nothing.
- The outer radius reaches 0.29 tile widths in the first 10% of active. The core radius is 68% of the shell radius. The shell completes 1.35 turns, reaching full speed at 25% and braking at 90%. Both layers collapse to a faint line on the last active frame.
- The shader generates a periodic mask in cylindrical UV space with axial distance measured in tiles. Both surfaces blend with back-face culling and depth testing. Their shared origin preserves core-before-shell order. Neither writes depth.
- In VFX Preview press 3, toggle Core and Shell independently, and use F5 to reload the fragment shader. Placement moves the caster one tile behind the target. Contact rehearses the initial response only. Damage pulses, gathering, frost and impact particles are outside this prototype.

## Phase 5 as built

Battle and preview share a CharacterBillboard per actor. Main owns the shared quad and character shader. Actor views borrow the current atlas frame and shadow texture. Animation, movement and gameplay timing stay with their existing owners.

- Anchor a camera-facing plane at the interpolated floor position. Convert the existing projected sprite width and offsets to plane units using the camera projection at that depth. This retains the authored proportions, enlarged action frames, shake and visual height. Each actor has one plane of depth, with no modeled body thickness.
- The solid draw writes depth for fully covered pixels. A second draw blends the complementary soft edges and partial alpha without writing depth. A fading actor skips the solid submission. Transparent texels are discarded in both passes. The shader handles status tint, hurt flash and mana glow.
- Draw warning corners and ground layers, including shadows, before the mesh queue. Frost shells, guards, ribbons and existing particles remain in the post-resolve sprite pass and can still overlap foreground geometry.
- The hidden preview check puts a two-texel actor in front of and behind a solid prop. It checks coverage, the transparent hole, hurt flash and half-opacity death fade with each supported MSAA mode.

## Phase 6 as built

1. ParticleEngine and Emitter still own pooling, schedules, physics and anchors. Particle supplies common size and tint sampling. The preview supplies its own seeded engine and can skip collection while simulation continues.
2. Main owns one reusable ParticleBatch with a dynamic vertex buffer, fixed quad indices and a shader. ParticleFrame keeps reusable quad storage up to the largest observed count. Collection copies position, axes, packed color and atlas region, retaining no pooled Particle. Sorting uses the camera-forward dot product of each center, with stable ties.
3. WorldRenderer draws opaque meshes first. Before each transparent mesh it drains particles further away than the mesh origin, then submits the mesh. Equal-depth particles follow that mesh. The remaining particles finish before MSAA resolve. Per-center ordering remains approximate for large overlapping transparent surfaces.
4. MeshRenderer draws indexed ranges from the current 1,024-quad page. Adjacent compatible particles can share a draw across emitter boundaries. Program and projection bindings are reused within a draw group. A page boundary changes upload size and draw count without limiting simulation.

See [particle authoring](PARTICLES.md#3-render-integration-as-built). Run core:test and the hidden preview checks for camera orientation, perspective stretch, stable order, moving across a character, transparency, animated atlas blending, cleanup and page boundaries. The desktop stress probe submits 2,049 same-material particles across two emitters in three draws. Legacy ribbons still render after resolve, so wakes authored against their projected height may require alignment when ribbons migrate.

### Two-cast Flame Claw measurement

In the Phase 6 desktop run on the RTX 4080, the mesh ribbon path measured 4.70 ms median, 5.39 ms p95, 113 total draws, 43 shader binds and 3,192 allocated bytes per frame. The Phase 5 run on the same machine measured 3.82 ms median, 4.97 ms p95, 98 draws, 42 shader binds and 3,964 bytes. Both measurements cover the entire render including GPU completion. Mixed texture and blend order can split batches. Recheck this scene during stabilization before deciding whether to pack more particles onto shared atlases.

## Phase 7 as built

The existing Blender prism and four-shard fan exercise the shared environment pass in battle, Arena Preview and VFX Preview. Their placements, lighting pulse, point lights, baked shadows, contact patches and ink contours stay in the cave. No additional prop occupies the board.

### Export and verify

The linked prism in `art/blender/environments/CrystalStudy.blend` supplies both deliveries. One Blender unit equals one game world unit. Blender (x, y, z) becomes (x, z, -y) at export. Keep the local pivot and the fan's individual node transforms. Use uniform scale with the prism shader. The exporter bakes color ramps to vertex colors and keeps normals and UVs.

Run this from the project root with Blender 5.3 on PATH to verify both temporary exports and the existing runtime files without replacing them.

```powershell
blender -b --factory-startup --python-exit-code 1 -P tools/export_crystal_study.py -- --check-prisms
```

The round trip checks bounds, triangle counts, vertex color presence and transformed position/UV pairs within 0.0001. Expect 44 triangles for the single and 176 for the fan. Omitting the check flag publishes the full crystal study after verification.

### Runtime ownership

- CrystalCave owns GlbAssets. Its place method loads a GLB once per path and returns a ModelInstance for each placement. The original instances still feed the shadow and contour builders. Release the cache after all borrowers when the scene is replaced.
- GlbAssets.collectStatic accepts a placement, a Java MeshMaterial and a destination list. It multiplies placement by each node's global transform once and preserves each mesh part's offset and count. Recollect after changing a placement. Use rigid triangles only. Skinned animation, morph playback and automatic translation of Blender materials are outside this path.
- CaveCrystals supplies the prism shader, eye, key light and per-cluster pulse. WorldRenderer.drawEnvironment draws opaque parts at the original point in the cave pass using the same MeshRenderer as combat. Transparent meshes go through the sorted queue. Specialized terrain, water, foliage and contour paths remain in place.
- The hidden VFX Preview checks shared fan geometry, four distinct placements, mesh release and occlusion of a character, particle and Ice Beam by a test placement of the actual prism with an unlit material.

## Phase 8 as built

Flame Claw and Wind Strike share the world mesh renderer. Each cast builds one camera-facing plane during windup. RenderContext.placeRibbon preserves the authored screen reach and height. If the lowest blade vertex would intersect the panels, it moves the plane toward the camera along the view rays and scales it proportionally. The lowest point clears the floor by 0.04 world units. This placement assumes the fixed battle camera. Re-evaluate it if camera motion is added.

1. RibbonGeometry keeps the CPU curve, normalized UVs and lane data. MeshPrimitives.ribbon expands local XY to XYZ once. SkillShaders owns the resulting meshes and reloadable programs. Each RibbonStroke binds its own time and signed transform through MeshMaterial with premultiplied blending and no face culling.
2. Active casts and released VisualScene tails both call VisualComponent.submit. VisualGroup preserves authored submission order and preview filters. Fire and eddy update after their parent and submit before it. Their translation matches the blade so the stable depth sort preserves their relative order.
3. Main owns WorldSprites. It collects sprite vertices in reusable 256-quad pages, splitting draw ranges at texture and layer boundaries. It shares the packed-color shader and quad layout with ParticleBatch. PlayState uploads the attachment geometry before the mesh pass. Both layers test depth without writing. Wake particles sample the same plane at birth and subsequently simulate in world space.
4. BillboardRibbon, RibbonMesh, RibbonMaterial, the legacy CPU fallback, its Gradle switch and unused inverse floor projections were removed. No strike draw interrupts SpriteBatch.

### Retained paths

- BeamQuad still supplies sprite rendering, span and intensity for Thunder, Flame Torrent and Miasma Beam. Revisit each during its redesign.
- SkillShaders retains sprite helpers for Dark Blast, Wind Slash, Shield, Frost Trap and freeze. Menu and overworld particle draws still use SpriteBatch.
- Terrain, foliage, shadows, water, mist and contours retain their specialized lighting and pass requirements.

### Verification and baseline correction

The old scripted harness bypassed SkillInstance's first combat tick. After the submission guard was added, those casts could skip the blade and attachment while still rendering particles. Treat the Phase 5 through 7 two-cast measurements as incomplete. The corrected harness submits the scripted visual and its released scene explicitly. It checks that disabling each layer changes contact pixels, that a foreground blocker hides the strike, and that interruption, release, expiration, repeat draws and material swaps behave consistently.

Run `./gradlew core:test lwjgl3:shaderCheck lwjgl3:meshRenderCheck lwjgl3:clawRenderCheck lwjgl3:vfxPreview -PvfxCheck`. The preview verifies signed placement and floor clearance for both directions on every row. The strike harness writes snapshots under `lwjgl3/build/claw-check`.

Two visible Flame Claw casts at contact, 1280 by 720, RTX 4080, MSAA off, bloom on, 30 warmups and 100 measured frames with GPU completion. These are separate local runs. Phase 9 should revisit batching and allocation costs.

| Path | Median | p95 | Draws | SpriteBatch flushes | Shader binds | Allocated bytes/frame |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Corrected pre-migration mesh | 4.92 ms | 5.97 ms | 117 | 3 | 48 | 4,095 |
| Shared world pass | 5.43 ms | 6.60 ms | 120 | 1 | 48 | 4,830 |

## Phase 9 as built

Run the Phase 8 verification command twice to compare independent launches. ClawRenderCheck supplies seed 42 to SpawnSystem through GameScreen as well as seeding MathUtils and combat particles. The ordinary game constructor still uses a fresh random generator. The previous harness could select different enemies on each launch. Against the last Phase 8 captures, 20 of 29 frames matched exactly and the remaining nine differed only within the same enemy rectangle. All 29 RGBA images matched between the two seeded launches with MSAA off.

The harness creates three additional battles, each disposed during Flame Claw contact. For each supported MSAA mode it renders at 960 by 540, resizes to 1280 by 720 and checks the frozen image and each strike layer with bloom. Single-sample comparisons are exact. Multisample comparisons allow one level per 8-bit channel, including when detecting whether a layer contributed. After warmup each cycle ended with 22 managed meshes, 215 managed textures, 32 managed shaders and four managed framebuffers on this machine. The test compares successive counts instead of hardcoding them. These counts exclude raw desktop GL objects and unmanaged resources.

### Local measurements

Same two-cast setup and instrumentation as Phase 8, now with fixed enemy selection. Times include GPU completion and profiling overhead. Allocation is for the render thread across the scene.

| Launch | Median | p95 | Draws | Particle draws | SpriteBatch flushes | Shader binds | Bytes/frame |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| A | 5.90 ms | 16.99 ms | 120 | 30 | 1 | 48 | 4,971 |
| B | 5.31 ms | 6.73 ms | 120 | 30 | 1 | 48 | 5,036 |

The p95 spread warrants more samples before attributing a timing change to the renderer. The 80 particles used 30 draws within one page. Increasing page capacity cannot reduce those draws. Keep transparent order intact. If particle cost becomes limiting, measure splits by texture, blend mode and intervening mesh before repacking compatible textures. No batching or resource ownership changes were required for this phase.

## Ice Beam after stabilization

The Phase 4 cylinders were a prototype. Edit art/blender/vfx/ice_beam.blend and run
`blender -b --factory-startup -P tools/export_ice_beam.py` to export and reimport the GLB.
The optional `-- --create` regenerates the Blender source and replaces manual edits.

SkillShaders owns the GLB through GlbAssets, the focus plane and the reloadable shader. The five identity nodes each contain one UV-mapped mesh. Orb is a faceted sphere. Gather comes from seven editable Bezier splines in Gather guides. The exporter samples their control points into tapered strips. Keep each endpoint at the local origin. Lance and Fins span normalized lane X with radial dimensions in YZ. Fracture faces back toward the caster. The Ice Beam slot currently demonstrates an element-neutral effect. Preview Beam toggles the focus, lance and contact mesh. Accents controls the gathering ribbons and wrapped strips. Particles and bloom retain their own controls.

### Beam study and reference review

The preview can stretch the windup to 24 frames for comparison. Combat keeps its 13-frame startup. Both use the same normalized charge and release curves.

The [Unity portfolio clip](https://youtu.be/4D-xS7QJhmY) supplies visual timing. In the 60 fps capture the dark launch starts around frame 219, the full stream settles around 231 and remains broad through 394, then contracts to a thread around 398 and leaves sparks around 400. The [Roblox Studio timelapse](https://youtu.be/gh29Z7Z51DY) demonstrates a separate construction method. Its author describes rotating multiple curved beams around a luminous part and varying their properties. The original Unity implementation is unknown.

| Cue | Game implementation |
| --- | --- |
| Gathering and release | Fixed-step motes and seven curved strips converge at the cast origin. The ball compresses before a rotating four-point glint over the final startup ticks. Timing derives from the existing startup length. No lane coverage before ACTIVE. |
| Launch | Local high-contrast flash, split jets and a short reversal in the shader. No screen-wide flashing or floor symbol. |
| Sustained stream | Blender supplies the throat, shaft silhouette and curved fins. The vertex shader adds a small traveling ripple. The fragment shader uses tile distance for scroll and a radial coordinate for dark cuts. Two Fins instances use different rotations, lengths and scrolling speeds. |
| Reach | The luminous center reaches the outer edge of the final tile in either direction. Only the peripheral strokes feather out early. |
| Hits | HIT and BLOCK add a short fracture and particle spray at the existing contact. The source video has no visible target. In game, the central jet ends at the lane boundary. |
| Edge flow | Two fixed-step emitters sample the shaft profile on opposite edges. Streaks start along the lane, then drag slows them while outward acceleration separates them from the core. Emission ends at collapse. |
| Collapse | BeamMotion derives width and travel from active progress. The last tenth narrows to a bright thread. A burst distributed over the spent span drifts and falls in world space after the thread disappears. |

Both review passes used the same game camera. The first flagged regularly spaced dark hoops, a flat cutoff and a dim release. The second prompted shallower strokes, a narrower throat for adjacent targets and a less regular aperture. Subsequent art review removed the aperture entirely. Real-time combat compresses the source timing into existing frames. Gather and recovery motes use the combat particle engine. Only the pinpoint, rotating star and local launch flash use the camera-facing effect plane. Element-specific styling is deferred.
