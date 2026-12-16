# Battlefield art

Use [the art direction](../../artReferences/ART_DIRECTION.md) and review the composition through the locked gameplay camera.

- Start a new environment from `templates/Battlefield.blend`. Leave its camera and layout guides intact.
- Edit `BattlePanel` in [the panel library](libraries/BattlePanel.blend). The red preview shares the blue source mesh. F12 shows both color attributes selected by Object Pass Index (0 blue, 1 red). Use only the source object for future export. Keep the bottom-center origin, 1.335 × 1.210 footprint and 0.030 standing height. The preview shader is Blender-only.
- Continue cave edits in `environments/CrystalStudy.blend`. Use F12 to see the illustrated materials. The solid viewport shows simplified colors. Toggle collection 03 to inspect the panel and flat area guides.
- Edit Prism, Prism fan, Ember cap, Basalt, Sedge and Dawn bloom in `libraries/CaveProps.blend`. Edit shared geometry in Edit Mode. Preserve mesh names when rebuilding linked props. Save and reopen the environment to reload links.
- Keep relative library links. During first-pass review use one placement per design, including one pool. The fan may reuse Prism internally. Keep the cave shell and shoreline in the environment. After approval use linked duplicates or collection instances for repeated placements.
- Follow the [authoring split](../../artReferences/ART_DIRECTION.md#environment-authoring-and-review). Keep view-dependent effects in the runtime plan. Use Blender lighting to inspect form and contact.
- Reopen the saved scene, check links, the 11 × 5 panel footprint and the 12.4 × 6.7 flat zone. Review the camera render and a 1920 × 1080 panel preview with an independent agent. Correct issues and check again before delivery.

Keep iterations in the same files and use Git for history. Keep temporary captures in `lwjgl3/build/arena-preview/` and update the review baseline when a new pass is approved.

## Nature panel study

Open [NaturePanel.blend](libraries/NaturePanel.blend) and press F12 for the fixed layout. Collection 01 contains the four reusable models, each placed once. The rear creeper, curled tendril, leaf fan and Moonveil orchid have local roots for placement. Collection 02 supplies the perforated moss and four grass groups. Collection 04 holds the placement empties. Move an `Anchor_<name>` empty to adjust a placement, keeping its single mesh child in local space. The fixed layout uses all nine anchors including the optional orchid. Collection 03 contains the camera and a relative link to the clean-bevel slab. Keep that slab out of vegetation exports.

Spread moss and grass across the top, including the standing area. Leave irregular patches of the slab visible between vines and at the edges so the ownership color shows through. Keep growth crossing the center and leave the hidden underside bare. Sprite depth is a separate runtime concern.

The study uses open, two-sided foliage and a shared `Albedo` color per vertex. Interpolate from dark roots to brighter tips. Keep narrow veins and folds, and avoid assigning a single flat color to each polygon strip. Run `blender --background --factory-startup --python-exit-code 1 -P tools/export_nature_panel.py` from the repository root. The exporter writes the nine anchor and mesh pairs to `assets/models/panels/nature_panel.glb`. It reimports the result to verify transforms, topology counts, UV layers and wind weights before replacing the runtime asset.

Keep the two UV maps in order. In Blender, `Blade` uses U across the leaf or petal (0.5 at the vein) and V from root to tip. glTF flips V so the shader reads 0 at the tip. `Style` stores a constant U per face with 0 for moss, 1 for grass, 2 for stems and vines, 3 for leaves, 4 for petals and 5 for pollen. Leave V at 1. These are shader inputs, so overlapping UVs are intentional. The game adds the ink and cel bands. Review them in battle.

The Blender study shows all pieces. In battle, `NatureLayout` varies the four grass groups, foliage transforms and secondary tendril around their authored anchors. Moss keeps its openings. The orchid is eligible on one row per column, staggered by two rows between adjacent columns. Only eligible Nature tiles bloom. Reflections move the orchid root while the petals remain camera-facing. The shader uses the spare Style V component for violet, coral or aqua petal color. Vertex alpha drives wind.

For a reproducible review, add `-Devoforce.natureSeed=42` to the desktop game's JVM options. Without the override each battle gets a new cosmetic seed. Compare the opening columns, cast Flame Torrent across them, and check that reverting a cell to Nature restores its composition. Inspect the full board for readable boundaries and HP text.

### Shared Nature edges

Java builds one tapered moss strip with a vine along its center for each connected pair. The tile with the lower column or row owns the link. Each end snaps to a nearby vertex on the reflected moss mesh. Keep moss vertices near all four sides when revising the model, and preserve the moss and creeper style IDs used to sample the two colors. The renderer reserves negative Style V for wind-free connectors.

The starting board has six links within the two teams and three across the center. One seeded center row stays clear, and the other crossings are 18% narrower. Tune the placement and territory rules in `NatureLayout`, and the strip profile in `NatureBridge`. Review the center line after changing a row to Fire and after restoring it to Nature.

### Nature motion

Author vine V from root to tip so the traveling light follows the stem. Java assigns lengthwise UVs to the generated connectors. Keep the ground at slab height so growth emerges through the surface. The shader handles motion and lighting, while the existing combat particle system supplies drifting pollen and fading motes.

Review the opening board at full height, then convert a row to Nature and back to Normal. Watch for growth starting from the slab, linked vines following the newer tile and the old links disappearing on loss. Check a direct change to Fire separately. The replacement terrain must be visible immediately.

## Crystal Cave composition baseline

Use the [empty cave](review/facet-cave.png), [plain grid](review/facet-panels.png), [back-row guard at 720p](review/cohesion-guard-720.png) and [attack at 1080p](review/cohesion-attack-1080.png) to compare future layouts. These captures show one of each prop at the default 4× MSAA setting.

The first-pass review retained the current materials and lighting. The darker crystal and mushroom silhouettes hold up beside finer leaf and stone lines. The warm petals and cap remain distinct against the cool rock. Preserve the open floor behind the back row, especially between the fan and pool where the thin blue guard effect has limited contrast at 720p. Check the right prism against characters on the outermost red tiles.

In a temporary preview harness, all 32 plain panel interiors stayed unchanged across 193 samples of the 24-second loop at each resolution. Samples were 0.125 seconds apart, with a 0.06 world-unit inset from each tile boundary to exclude the gaps and edges. Both full frames matched their starting RGB values at the end of the loop. Separate scripted battle runs exercised movement, attacks and guard over 250 frames at each resolution. The FPS readouts in those captures reflect the test harness.

## Export and preview

For the clean-bevel panel, run the following from the repository root. Only the blue source object is exported. Its two corner color sets drive both sides at runtime. The exporter checks the dimensions and triangle count after reimport.

```powershell
& 'C:\Program Files\Blender Foundation\Blender 5.3\blender.exe' -b --factory-startup --python-exit-code 1 -P tools/export_battle_panel.py
.\gradlew.bat lwjgl3:arenaPreview -ParenaCapture
```

Compare `panels.png` and `panel-glow.png` in the preview directory. Only the nearest left and farthest right cells should brighten. Interactive reload (**R**) replaces the panel asset as well as the cave.

Save the library and scene. From the repository root with Blender 5.3 and Java 25 installed, run the following PowerShell commands.

```powershell
& 'C:\Program Files\Blender Foundation\Blender 5.3\blender.exe' -b --factory-startup --python-exit-code 1 -P tools/export_crystal_study.py
.\gradlew.bat lwjgl3:arenaPreview
```

Use **R** after re-exporting, **1** to toggle the 32 panels, **F12** to save a frame and **Esc** to exit. Run `.\gradlew.bat lwjgl3:arenaPreview -ParenaCapture` for automatic 1920 × 1080 captures at `lwjgl3/build/arena-preview/{cave,panels}.png`. The preview draws GLBs with the battle renderer. It omits characters, elemental surfaces, HUD and bloom. Use `.\gradlew.bat lwjgl3:run` for the full game.

### Editing rules

- Keep floor, walls and shelves in `02   Shell`. Keep `Spring | Water` aligned with the basin. Both GLBs use the shared world origin under `assets/models/environments/crystal_cave/`.
- The exporter reads the linked props in `04   Review | one of each` and writes local-space GLBs under `assets/models/props/cave/`. Edit the shared mesh in Edit Mode. Keep one instance of each design and a single fan collection instance. The fan's internal rotations and offsets belong to the prop.
- Change world placement in [CrystalCave.layout()](../../core/src/main/java/com/silverignis/environment/CrystalCave.java). Moving a prop in Blender only changes the reference composition. Restart the preview after Java changes. Multiple entries with one file path share a loaded model.
- The exporter supports static meshes, base swatches, UV Y gradients and generated height gradients. It stores colors on mesh corners. Check changes to material graphs or modifiers in the actual preview. Blender noise, shadows and preview lights stay in Blender.
- Commit the verified GLBs with their sources. The game loads them directly. It never invokes Blender. Gradle regenerates the asset list.

### Source and runtime comparison

Compare the [template](templates/Battlefield.png), [Blender study](environments/CrystalStudy.png) and [runtime battle](review/facet-battle.png) for framing and placement. Use the running preview to check moving effects, contact shadows and lighting. Reload after exporting changed geometry to rebuild the shadow map.

### Illustrated stone

Edit [slate.glsl](../../assets/models/shaders/slate.glsl) for the procedural color washes and bands. Use R to reload the shader. Edit [SceneContours.java](../../core/src/main/java/com/silverignis/environment/SceneContours.java) for stroke widths and crease selection, then restart the preview. Check the pool edge and basalt silhouette at gameplay size.

### Animated spring

Keep the water horizontal and in one mesh with one material. Re-export after editing the bank or basin, then press R to regenerate the depth and shoreline map. Adjust surface color, foam and motion in [spring.frag](../../assets/models/shaders/spring.frag). Use integer multiples of the phase for seamless motion. Capture mode saves `spring-2s.png` and `spring-loop.png` alongside `cave.png` for motion and loop checks.

### Crystal material

Keep each shard separate in Blender so the shader can use its local axes. Model the facets and leave highlights to the renderer. The cores simulate depth while the surface stays opaque.

Tune the mineral colors, core and highlights in [prism.frag](../../assets/models/shaders/prism.frag), then press R in the preview. For pulse timing and light intensity, edit [CaveCrystals.java](../../core/src/main/java/com/silverignis/environment/CaveCrystals.java) and restart the preview. Check that the fan reads as individual shards and the single prism's tip retains distinct faces at gameplay size.

The prism shader uses the shared cel bands. Adjust the silhouette and ridge weights in `SceneContours.crystalEdge`. Keep interior lines lighter so the core stays visible. Check the small front shard against the rest of the fan at both ends of the pulse. The crystal strokes share the stone ink mesh and add 156 triangles in this layout.

### Vegetation

Keep the flower and sedge origins at ground level. The runtime bends each plant as a unit over eight seconds. Keep the movement small because the shadows stay in the rest pose.

Preserve UV0 on each leaf and petal. U runs from edge to edge with the midrib at 0.5. After glTF export, V runs from 1 at the base to 0 at the tip. Keep the full UV rectangle for each blade. Packing them into an atlas would move the ink.

Blender supplies the leaf gradients and petal pigments. [flora.glsl](../../assets/models/shaders/flora.glsl) uses them to distinguish foliage, petals and pollen, then applies cel bands and colors the edges inside the existing mesh. Adjust the shader and press R. Check that yellow-green tips stay distinct from the gold flower center, and inspect narrow leaves at 720p. Tune sway amounts in [CrystalCave.java](../../core/src/main/java/com/silverignis/environment/CrystalCave.java) and restart the preview.

### Ember cap

Inspect the [close-up](review/ember-detail.png). Keep the mushroom mesh closed with smooth outward normals. Preserve the pink-violet cap and cream stem vertex colors. If the cap shape changes, check the local dome in [ember_cap.glsl](../../assets/models/shaders/ember_cap.glsl) against the new crown. It controls the highlight shape under the key light.

Tune the band thresholds in the material shader and press R. [cel.glsl](../../assets/models/shaders/cel.glsl) provides the shared three-tone function. [CaveMaterial.java](../../core/src/main/java/com/silverignis/environment/CaveMaterial.java) sets optional outline color and width in world units. Restart after Java changes. The outline draws the mushroom's expanded back faces, adding one draw and 4,352 triangle submissions for this prop. Review thin, open geometry separately before using this technique on foliage.

### Cave atmosphere

Leave the air clear in Blender. [CaveAir.java](../../core/src/main/java/com/silverignis/environment/CaveAir.java) places mist above the water and motes around each crystal. Recheck the back shoreline and grid clearance after moving the props or changing the pool.

Edit [air.vert](../../assets/models/shaders/air.vert) for drift and [air.frag](../../assets/models/shaders/air.frag) for shape and opacity. Press R to reload. Keep whole cycles per 24 seconds and fade motes at both ends of their travel. Compare `cave.png` and `spring-loop.png` to check the loop.

### Cave lighting and color

Keep local material colors in Blender. Tune the key, fill and point lights in [CrystalCave.java](../../core/src/main/java/com/silverignis/environment/CrystalCave.java) and restart the preview. Keep the overhead key first in the directional lights.

Use [slate.glsl](../../assets/models/shaders/slate.glsl) to shape the warm opening, cool shadows and foreground falloff on the stone. Press R to reload. Check that the rear wall catches the spring light, detail remains visible in the dark rock, and the single prism's glow stays clear of the enemy silhouette throughout its pulse.

The current overhead intensity is 1.125, half the value used in the first lighting pass. The independent fill, pool and crystal lights keep their original settings from that pass.

### Edge quality and rendering cost

Use **F3** in the desktop game or interactive arena preview for render statistics. **F4** cycles Off → 4× → 8× → Off for the session, starting at 4× and skipping unsupported modes. Compare the same frame at [Off](review/msaa-0.png), [4×](review/msaa-4.png) and [8×](review/msaa-8.png) at native size. The [battle](review/facet-battle.png) resolves the 3D scene before sprites and bloom. Check diagonal stair steps here before adding geometry to smooth a silhouette.

At 1920 × 1080 on the RTX 4080, the 3D pass including panel surfaces and color resolve measured 0.181 ms Off, 0.221 ms at 4× and 0.249 ms at 8×. These are medians of 14 warmed blocks of 300 renders per mode using OpenGL elapsed-time queries in a temporary harness, alternating quality order. Sprites, bloom, HUD and presentation were excluded. Nominal extra RGBA8 and depth16 sample storage is 47.5 MiB at 4× and 94.9 MiB at 8× before driver padding.

The overlay shows the average frame interval over roughly a quarter second, including VSync and frame caps. Counters show a single sampled frame and exclude the overlay itself. Use **1** in the preview to compare submissions with and without panels. In battle expect additional draws from effects, sprites, post-processing and the HUD. Close F3 for timing benchmarks to avoid instrumentation overhead.

The eight GLBs total 693,864 bytes on disk and draw 14,518 base triangles with the review layout. Including generated contours, contact shadows, mushroom ink and air, the cave submits 23 draws and 21,528 triangles. The battle adds 32 panel slab draws. The directional shadow map is baked on load.

Desktop spot check at 1920 x 1080 on a GeForce RTX 4080 with driver 610.88. A temporary LWJGL harness repeatedly called the environment update and PlayState render with a stationary encounter, VSync off and no frame cap. Timings below are medians of four warmed 500-frame block averages, measured with GPU completion at each block boundary. The first block for each mode was discarded. They exclude simulation, HUD, window presentation and initial loading.

| Render configuration | Approximate ms per frame |
| --- | ---: |
| Cave draws skipped, panels and post-processing retained | 0.74 |
| Single-sample battle render | 0.77 |
| Single-sample render stopping before bloom and final screen copy | 0.27 |
| 4x MSAA prototype on the 3D pass with bloom and final copy | 0.82 |

Small differences vary with GPU clocks and CPU/GPU overlap. Recheck on target hardware and during busy combat before setting a graphics budget.
