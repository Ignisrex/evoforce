# Evoforce visual architecture

Design and phased implementation plan, 2026-12-22. The five design discussions establish the direction below. Class names, migration order and scope beyond battle are proposals. See [SPEC.md](../SPEC.md) for current behavior.

For the subsequent migration of characters, particles and meshes, see [World rendering](EvoForce_World_Rendering.md). That roadmap has its own phase numbering.

## Scope and boundaries

Start with skill visuals. Keep the shared parts usable by characters, statuses, terrain accents, pickups and overworld effects. UI stays outside this system. A future scene can use the same component lifecycle, resources, anchors and rendering submissions without having a combat simulation. Existing terrain, environment and character renderers can participate without first being rewritten.

Keep three decisions independent.

1. **Lifetime** determines who updates an effect and when it ends.
2. **Attachment** determines how it gets its position and orientation.
3. **Rendering** determines its ordering, material and drawing backend.

A burning status follows an enemy but can outlive the attack that applied it. A ground eruption can remain at the hit location after that enemy moves. Both can draw through the same backend.

## Current baseline

- `SkillInstance.tick` runs at 60 Hz. Gameplay can resolve before its visual finishes. `CombatSystem.hasActive()` checks unresolved gameplay, while cleanup uses `isFinished()`. Preserve that distinction. See the [fixed simulation design](EvoForce_Fixed_Simulation_Refactor_Design.md).
- Flame Claw exports three billboard ribbons from Blender. `SkillShaders` loads local quads, samples their centers and transforms vertices on the CPU. `ClawFlames` draws animated attachments behind the blades. The moving emitter still traces a separate mathematical curve. The fire atlas and material are the visual regression reference.
- `PlayState` resolves the 3D arena and panels into the battle frame, clears depth, draws warnings and flushes `WorldRenderer`, then applies bloom. Ground draws first, billboards sort back to front and overlay draws last. Emitters sort as units. The HUD is separate.
- The current Java tree contains no `BattleVfx` or `ClashEffect` implementation despite older references in the spec. Projectile clashes notify the participating instances. `ParticleEngine` owns live particles. Introduce a new owner for detached components when needed.

## 1. Composition and ownership

**Agreed.** Keep Java-authored skill visuals as directors. They select resources, construct components, respond to events and control choreography. Automatically update, submit and clean up registered components. Allow explicitly manual components. A drawing helper or resource needs no lifecycle of its own.

**Proposed scene model.** Give each active scene a `VisualScene` that manages effect groups and independent components. A group is a handle to a set of components with a common lifetime. The same concept can serve a cast, character, status or world object. Avoid requiring noncombat effects to implement `SkillVisual`.

| Owner | Responsibility | End condition |
|---|---|---|
| Application resources | Shared geometry, shader programs, material definitions, textures, clips and sampling data | Dispose GPU resources once at owner shutdown |
| Scene | Local services, registered groups and detached effects | Cancel remaining work on scene disposal |
| Parent group | Playback, transforms, attached components and continuous emitter handles | Release on normal end or cancel immediately |
| Particle engine | Live particles, pools and emitter simulation | Natural expiry or explicit channel cleanup |
| Combat simulation | Damage, action timing, interruption, hitstop and coverage | Independent of visual completion |

**One update owner per component.** During migration retain the existing skill tick for cast-owned components. The scene advances only detached components and explicitly scene-owned groups. If a group later moves to scene scheduling, remove its old update path in the same change. Registration for drawing never implies a second tick.

- Register parents before dependents. Update in registration order. Choose draw order separately. Defer structural changes during iteration so spawning or detaching never advances a component twice.
- Ready components can start or cancel. Playing components can finish naturally or release. Release stops new work and allows a tail. Cancellation ends immediately, including before activation. Cleanup must be safe to repeat. Interruption can play a bespoke release before normal cleanup.
- Default attachments end with their parent. A scene-owned effect can track any valid read-only anchor. Choose what happens on anchor loss at construction, such as finish at the last position, release or cancel. Detaching transfers ownership once and drops references to the former cast. Prefer spawning directly under the correct owner.
- Inject shared resources through factories. Inject scene services separately. A shared library must never retain a scene, combatant or live cast. Preserve simple one-shot calls for small effects.

## 2. Time and hitstop

Declare clocks per component and allow several components to share one clock. Advance each automatic clock once per fixed tick. Permit manual control. Interpolate previous and current samples for drawing. Holding or seeking sets both samples to the held or requested time.

| Source | Use |
|---|---|
| Normalized action phase | Fit authored intervals to changing startup, active or recovery frame data |
| Continuous visual time | Flame flicker and energy flow through localized hitstop |
| Controlled playback | Seek, hold, resume and finish at authored markers |
| Particle age | Independent particles continue by default, with optional emitter timing controls |

Support frame and second APIs. Gameplay frames use 60 Hz. Convert authored frames using the clip's declared rate. At phase boundaries sample the marker exactly even when phase progress never reaches 1. Preserve a fixed-length tail where intended. Scene pause suspends presentation as well as combat.

Initial policies are ignore localized hitstop, follow caster, hold on this effect's confirmed contact and manual. Use resolved stop information associated with the contact. Multiple simultaneous targets must not add their stop durations. Avoid freezing a completed attack on a later unrelated caster hit. Define and test overlapping stops against the combat controller before migration.

Flame Claw is the acceptance case. Its eight startup ticks currently map to twelve authored visual frames at 60 Hz. At ACTIVE the full crescent is visible. A normal confirmed hit holds the mesh and ink for 15 ticks while flames and sparks continue. A miss proceeds directly into the 20-tick dissolve. Changing startup must preserve that contact marker.

## 3. Events, state and feedback

Pass typed Java events directly from the skill instance to its visual. Use sealed interfaces and immutable records for discrete events. Keep continuous read-only state separate from event snapshots. Reuse targeting geometry for authoritative coverage and allow artistic offsets.

- Lifecycle events cover cast, phase entry, interruption and end. Spatial events cover landing, detonation or tile activation where required. Clash is an attack-to-attack interaction. A pulse is independent of how many targets it hits.
- A unified contact carries an outcome such as hit, block or parry, an immutable position, relevant applied stop information and optional read-only tracking. Copy coordinates, since a record containing a mutable vector alone is insufficient. Emit each resolved contact separately. Empty tiles never imply a successful hit.
- Derive outcomes from actual combat resolution, including exceptions such as lethal hits. Audit guard, parry, repeated hits and existing audio notifications before changing event production. See [guard and parry](EvoForce_Block_Parry_Design.md).
- Centralize universal feedback. Existing owners can continue to animate hurt, shield reaction, audio, camera and HUD. Avoid duplicate reactions. Skill visuals author unique elemental and artistic responses. Keep combat events out of the general scene component contract.

## 4. Geometry, materials and rendering

**Agreed hybrid backend.** Build a dedicated billboard mesh renderer alongside SpriteBatch. Keep one ordering authority for both. Use Flame Claw to prove the integration before migrating more skills. Existing beam helpers can remain during transition. Future beams get fresh visual designs and do not constrain the new interface.

- Geometry is reusable independently of materials. Java defines materials and defaults. GLSL implements shading. Declare required vertex layouts, coordinate conventions, texture inputs, uniforms and blend state. Validate compatibility at load. Set all draw-specific values explicitly.
- Ribbon U runs along the stroke and V across its width. Represent lane identity separately in the new layout. Translate the current UV bands at import for parity. Define origin, bounds, facing and axis conversion in the export contract. Add optional masks and attributes only as needed.
- Authored and dynamic geometry share compatible drawing interfaces. Allow different storage and construction. Use shared GPU buffers for static meshes. Keep CPU sampling data where needed. Per-cast state owns transforms, clocks and parameter overrides.
- Provide common placement at an anchor, fitting coverage, mirroring, scaling and rotation. Allow full custom positioning. Distinguish local, world, billboard, ground and screen coordinates.
- Support grouped submissions with one sort position and explicit internal order, plus independently sorted components. For Flame Claw, keep attachment sprites behind the mesh in one group. Let detached impacts and emitters sort independently. Never reorder translucent content just to reduce backend changes.
- Prototype explicit SpriteBatch end, mesh draw and sprite resume at backend boundaries. Preserve projection, shader, color, blend factors, texture units, viewport, framebuffer, depth and culling state. Restore the state the next draw expects. Keep the existing battle target and bloom. Test alternating sprite, mesh and particle draws with overlays and multiple depths.
- Profile switches, flushes, draw calls, frame time and allocations against the existing path under identical loads. One backend still needs material, texture and blend transitions. A performance benefit requires measurement.

**Longer-term direction.** Give skill components one submission interface that can support a unified world renderer. First ship the hybrid path for skills. Replacing SpriteBatch for world billboards is conditional on the evidence below. UI and the existing 3D environment renderer stay outside this migration.

## 5. Attachments and particles

Keep directly attached animations separate from simulated particles. Sample the same authored geometry for both. Support local and transformed position, tangent and normal where available. Keep simple position anchors cheap. Add velocity and other data when needed. Start with base geometry sampling and document any mismatch with GPU deformation.

- Replace Flame Claw's duplicate tip formula with sampling of the center ribbon. Preserve stable root distribution, direction and the apparent airflow of attached flames. Allow geometry-based emission and optional authored masks.
- Sample inherited velocity once per update using displacement divided by time, with explicit handling for initial samples, teleports and zero delta. Retune existing effects where needed. Keep cosmetic randomness independent of gameplay. Check frame-rate variation.
- Retain particle pooling, channels, emitter handles, flipbook variants and shared elemental assets. Separate shared asset clips from effect definitions. Stop emission independently from the lifetime of particles already released. See [particle conventions](PARTICLES.md).

## Implementation sequence and acceptance gates

| Phase | Work | Evidence before proceeding |
|---|---|---|
| 0. Baseline | Record current Flame Claw, particle-heavy scenes, both facings, arena edges and relevant performance counters | Repeatable captures including real battle bloom, a miss and simultaneous contacts |
| 1. Rendering proof | Add the billboard mesh backend, compatible material binding and minimal resource injection. Keep the original draw path for comparison | Same silhouette, blade order, sprite and particle occlusion, shader appearance and bloom. Check resize, disposal, GL state and switch cost |
| 2. Shared geometry | Extract ribbon resource, transform and sampling. Move tip and attachments to the same data | An edited Blender curve moves both without a Java path edit. Two simultaneous casts remain independent |
| 3. Events and clocks | Add typed contact snapshots, phase markers, policies and automatic clock advancement. Adapt existing visuals incrementally | Deterministic tests for startup changes, hits, misses, lethal hits, blocks, parries, multiple targets, interruptions and unrelated hitstop |
| 4. Composition | Introduce managed groups, scene ownership, detached effects, submission groups and explicit factory dependencies | No double updates, leaked references, delayed battle completion or duplicate feedback. Scene transitions cancel correctly |
| 5. Particle integration | Add path emission, time-normalized inheritance and optional playback controls | Test at several render rates, pause, hitstop and emitter release. Retune regressions |
| 6. Validate reuse within skills | Build a second, visually distinct skill using the same drawing, timing and attachment capabilities | Demonstrate geometry or material reuse without skill-specific branches in the renderer. Review both skills in play before any wider rollout |

Run Java 25 Gradle tests and desktop compilation at each implementation stage. Run shader checks, ASCII validation and an in-game visual pass for rendering changes. Update SPEC.md as behavior and ownership ship. Keep the [running review list](EvoForce_Combat_Todo.md) brief.

## First implementation milestone

Limit the first change to phases 0 and 1. Use the accepted Flame Claw artwork, shader appearance, hitstop, attachment motion and particle behavior as controls. The only intended difference is how the three primary ribbons reach the GPU.

1. Capture the existing path through the real battle framebuffer. Keep a repeatable scenario with fixed inputs, camera, viewport and particle seed for comparison. Record frames during windup, first contact, held contact, release and the end of the dissolve. Include a shortened edge strike, both facings, two targets and an overlapping cast.
2. Load the current exported quad file once. Convert each quad to indexed triangles and unpack its lane and transverse UV. Keep local CPU data for sampling. Give the shared resource owner responsibility for disposal. Use the current projection and signed span for the vertex transform. Avoid changing the Blender export format in this step.
3. Route only the blade draw through the mesh backend at its existing sorted position. Keep the flame sprites immediately behind it and let the existing particle engine submit emitters normally. Restore drawing state before the next sprite. Keep a development-only switch for comparing the two paths with the same assets.
4. Compare captures at matching ticks, allowing for rasterization differences. Inspect character overlap, mirrored winding, edge alpha, bloom and the next sprite after each mesh draw. Test pause, resize and repeated battle entry and exit. Measure median and 95th-percentile frame time, draw calls, batch flushes, backend switches and allocations on the same hardware after warmup.
5. Keep the existing path available if ordering, stability or performance regresses. Record the cause before expanding scope. Once the mesh path passes review, remove the duplicate production drawing path and proceed to shared sampling.

### Phase 0 and 1 implementation record

The production default is now the static mesh for Flame Claw only. Run `.\gradlew.bat lwjgl3:run -PlegacyClaw` to compare with the CPU path. Keep the switch during playtest review. The exported quads and fire fragment shader remain unchanged. Local geometry, the shared pixel texture and the active SpriteBatch matrices are the inputs to the new draw. The renderer expects the existing 2D battle pass with depth cleared and texture unit zero.

Run `.\gradlew.bat core:test lwjgl3:compileJava lwjgl3:shaderCheck lwjgl3:clawRenderCheck --console=plain`. The desktop test writes pairs under `lwjgl3/build/claw-check/`. It injects scripted casts into the same sorted battle and compares post-bloom RGBA captures before advancing the scene. Both paths see the same combatants within each run. Enemy selection can vary between runs. The harness checks phase samples, held frames, edge coverage, opposite facings, overlapping casts, repeated battle creation and a smaller viewport. It exercises presentation without driving player inputs or resolving real damage.

On an RTX 4080, OpenGL 4.6, MSAA off, 14 pairs differed by at most 5/255 per channel. At most two channel values per frame differed by more than 2. The two-cast 1280x720 scene used 100 draws and 40 shader binds for both paths. SpriteBatch flushes fell from 19 to 17 with two mesh draws. Median times were 3.88 ms for SpriteBatch and 3.92 ms for mesh, with 95th percentiles of 5.43 and 4.88 ms. These are local observations from 100 alternating samples per path after 30 warmups, with GL profiling and GPU synchronization. They establish comparable cost on this setup. They do not predict performance across devices.

## Adoption beyond skills

Treat these as two separate decisions after phase 6.

- **Component adoption.** Trial one non-skill attachment, such as a burning status that follows a character after the originating skill ends. Verify cleanup on status expiry, death and scene exit. This can use the hybrid renderer.
- **Backend adoption.** Prototype custom quad batching only if profiling shows meaningful handoff costs or a concrete effect needs inputs the existing path cannot provide. Compare particle-heavy scenes first, including atlas animation, rotation, stretch and mixed blending. Keep particle simulation independent of the backend. Migrate character billboards, shadows and guards only after parity and a demonstrated benefit. Retain the hybrid path if the additional batching code does not earn its maintenance cost.

## Deferred

See the desktop preview below for strike replay. A general timeline editor, global wind, full world-space VFX depth integration and wholesale renderer replacement remain outside this plan.

## Phase 2 as built

The exporter still writes banded quads. RibbonGeometry validates each quad and keeps the original order for drawing and flame placement. U runs along the blade. The midpoint of each transverse edge defines the centerline. FlameClawVisual samples lane 1 by windup progress for the wake, while ClawFlames uses the start and transformed tangent of selected segments on all three lanes. These samples follow base geometry. Fragment shading can hide part of it.

SkillShaders owns the shared geometry, RibbonMesh and RibbonMaterial. The visual factory passes the CPU geometry and atlas clips into each cast. RibbonPlacement holds translation, signed reach and height scale. BillboardRibbon draws a borrowed mesh and material at the current sort position. The first material contract requires position, UV, lane, projection, placement, normalized time and one texture with premultiplied blending. The legacy comparison path shares the decoded geometry. Keep it through playtest review.

## Phase 3 as built

SkillInstance emits VisualEvent directly. DamageSystem.resolve reports damage, absorption, block and parry. CombatSystem.registerHit reports the stop applied to surviving targets and to the owning action. ContactResult carries only the duration attributable to this resolution. A contact contains a fixed world point and an optional tracking function that returns a fresh position or null after death. Beam pulses are independent of target count. Existing combat listeners still handle universal reactions.

AbstractSkillVisual delivers events to registered clocks before the director reacts and advances the clocks once after gameplay. Older visuals use the trigger adapter and mutable VisualState during migration. Flame Claw registers a confirmed-hit blade and continuous flicker. Windup follows frames 0 through 12. Leaving windup snaps to 12. Each landed contact requests its own caster hold, merged by maximum remaining ticks. Other caster stops cannot restart it. A lethal hit still bursts. Block, parry and absorption skip the burst. The blade ends at frame 32. A startup interruption ends immediately and a released active blade can finish its tail.

VisualClockTest covers phase fitting, boundary samples, independent policies, interruption and overlapping stops. ContactResultTest covers the damage and action controller decisions. The desktop comparison supplies scripted events for both renderers.

## Phase 4 as built

The reusable types live in com.silverignis.visuals. A VisualComponent starts once, can release into a tail and runs cleanup once on finish or cancellation. VisualGroup fixes its membership at start. Add parents before dependents, assign draw order independently and use addManual only when another owner advances the child. A group has one layer and depth. Use AbstractSkillVisual.spawn for an independently sorted effect, including a separate group. Pass resources and snapshots directly to detached components. Capturing the director or an entire combatant would keep the cast alive.

CombatSystem advances its VisualScene before ticking skills. After clash resolution it drains new submissions, transfers released playback groups and removes finished instances. The transfer tick belongs to the cast. On subsequent ticks the detached group advances its clocks without a caster or gameplay phase. Rendering never advances playback. End allows a tail, while closing the battle cancels active and detached effects and clears combat particles once. Screen hide handles transitions before deferred disposal. Planning does not close the scene.

FlameClawVisual.Resources is built at visual registry initialization. The two directional wakes and contact burst share definitions and create separate emitters per play. Stroke owns the sampled anchor. Fire depends on Stroke and draws first. Both transfer together after activation. Their nested classes are static and hold no skill or scene reference. Existing skill visuals continue through the trigger adapter. Particle simulation stays in ParticleEngine.

VisualSceneTest checks lifecycle, scheduling, independent submission, manual advancement, draw order and one-time release. The desktop check includes tick 33 during the handoff and tick 36 after expiry.

## Phase 5 as built

Flame Claw opts its wake and impact into fixed battle updates. The blade clock drives an EmissionPath sweep along the center ribbon. Smoke and sparks sample their own intervals on that curve. Stationary intervals produce no births. The phase change to ACTIVE supplies the final interval before automatic release. Existing particles and the contact fire continue through localized hitstop. The directly attached flames still use their own clock.

EmitterHandle controls all layers of one play. Anchor motion is sampled before particle scatter. The previous per-spawn spiral was replaced by normalized burst sampling, and its inheritance factor converted from displacement per spawn to a fraction of velocity. Fixed and variable updates have independent cosmetic random streams. See PARTICLES.md for API details.

EmitterTest covers motion, pause and release, shared paths, final contact, burst endpoints, gameplay RNG isolation and simulated 30, 60 and 144 FPS schedules. The desktop comparison advances both particle schedules and captures the same cast with each renderer.

## Phase 6 as built

Wind Strike uses one rising edge with a slipstream and crossing current. Its Blender coordinates are in world units at the target. Flame Claw instead spans the covered tiles using normalized reach. Both use RibbonStroke, which accepts a signed horizontal interval, world depth, a geometry/material pair, a clock and contact and end frames. An attached layer inherits the parent's lifetime even when it has its own clock. Declare the parent first and choose the draw order separately.

The wake uses lane 0 for Wind Strike and lane 1 for Flame Claw. Wind Strike reaches frame 10 of 26 on contact. The fragment shader uses that same ratio for the reveal. A hit emits directional streaks and a glint. The attached spiral keeps moving through hitstop. The skills retain their original combat definitions.

Run lwjgl3:clawRenderCheck to compare both backends in battle with scripted casts, including the wind material on the claw geometry as a separate rendering test. Both cards are starter deck members. Review their feel during play before expanding the system beyond skills.

## Desktop VFX preview

Run `.\gradlew.bat lwjgl3:vfxPreview` from the repository root. Press **2**, then **C** to inspect Flame Claw at contact. Step forward with **Right** and toggle Blade, Flames and Particles separately to see which layers advance during hitstop. **Reset** restores visibility. Choose **1** for Wind Strike.

- Press A or click Anchors to overlay tile centers, body centers, cast origins and positive world axes. The readout shows the caster?s world coordinates at the cast origin.
- Drag the timeline or use Left and Right to step one 60 Hz tick. Home and End jump to the boundaries. Space toggles playback, R restarts, L toggles looping and Escape closes the window.
- Select Hit, Miss, Block or Parry. Hitstop edits apply only to Hit and stay local to the preview. Switching skills restores the selected skill's default. Parry uses the combat constant.
- Left and Right in Placement mirror the cast and swap the attacking actor. Target tile and Row use one-based positions. Try a target at the far edge to check shortened reach.
- Edit the selected fragment shader in `assets/skills/shaders` and press F5. A failed compile leaves the previous material running and logs details to the console. Restart to reload geometry or Java changes.

SkillReplay scripts one post-dash strike with a stationary target. It reads skill frame data and sends visual events through the game factories. Scrubbing backward rebuilds the scene with a fixed particle seed. PlayState supplies the battle render passes. Layer switches affect drawing only. Use a battle to verify movement, damage, actual contact timing and multi-target interactions.

Run `.\gradlew.bat lwjgl3:vfxPreview -PvfxCheck` for a hidden GL check. It writes contact PNGs for each outcome under `lwjgl3/build/vfx-preview/`, compares repeat renders after rewinding and checks controls, edge placement and particle expiry.
