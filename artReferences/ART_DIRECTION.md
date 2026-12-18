# Evoforce — Art Direction

**Status:** Working visual direction; approved as a starting point for exploration, not a locked production specification.

**Purpose:** Guide human artists and coding agents creating models, materials, animations, environments, effects and supporting asset tools. Apply this document alongside the current game specification and implementation. Do not change gameplay or rendering architecture merely to match a concept image.

## 1. Creative vision

Evoforce is a stylized, illustrated 2.5D action roguelite about evolving fantastical creatures into increasingly powerful forms. Its visual identity is **ink-outlined comic-toon HD-2D**: expressive, vector-like graphic shapes, cel-shaded characters, hand-illustrated 3D environments and animated ink-style combat effects.

The world should feel adventurous, magical, colorful and worth exploring. It can be mysterious, imposing and dramatic without feeling bleak, oppressive or horror-driven. Equally, it should not become childish, goofy or excessively cute. Even undead creatures should feel like inhabitants of an imaginative fantasy world rather than realistic horror monsters.

The goal is to make the game look like a living fantasy illustration, with the depth and animation flexibility of 3D production and the intentional shape language of 2D art. This is not traditional pixel art, realistic 3D, generic anime fantasy, or a recreation of another game's setting.

## 2. Visual references and how to interpret them

| Reference | Use it for | Do not copy |
| --- | --- | --- |
| Hades / Hades II | Strong silhouettes, expressive graphic shapes, confident contours, directional light, environmental composition, contrast and combat readability. | Greek mythology, architecture, ornate costumes or a uniformly dark underworld aesthetic. |
| DuneCrawl | Hand-drawn textures on 3D geometry, illustrated contours, graphic shadows, restrained halftones and genuine spatial depth. | Its specific desert setting, characters or props. |
| Colored comics, manga and outlined vector illustration | Variable ink line weights, clean color fills, stylized proportions, sharp action shapes, selective hatching and screen-print texture. | Heavy crosshatching everywhere, giant speech balloons, constant speed lines or comic panels in the gameplay view. |
| Gametank example game-asset VFX reference | Flat, illustrated energy and smoke shapes, selective contours, expressive motion and strong impact silhouettes. | Generic luminous particle clouds or a single identical effect treatment for every element. |
| Evoforce's existing main-menu art | The emotional target: elemental diversity, wonder, inviting adventure, luminous accents, rich environmental colors, layered depth and the sense of a larger world. | Its exact rendering method, its sky lighting in underground scenes, or its menu layout as a combat UI specification. |

### Local reference images

**Current visual-direction concept board** — a provisional target for character treatment, cave composition and skill effects. It is a generated illustration, not a verified Blender render or screenshot. The board is useful but not a final art lock; improve its forms and materials during implementation. Do not infer exact tile counts, unit placement, character designs, palettes, mechanics or VFX timing from it.

![Current Evoforce visual direction concept board](EVOFORCE%20Crystal%20Cave%20Art%20Direction%20Board.png)

**Existing main-menu screenshot** — the user's mood and world-building reference. Note the distinct warm, green, water, frost and storm regions; a bright focal destination; shaded foreground framing; and the overall inviting fantasy adventure. Its visual style predates this direction and is not a shader or linework reference.

![Existing Evoforce main-menu mood reference](../assets/mainmenu_background.png)

If these images conflict with the written art direction or the actual game's geometry and mechanics, follow the written direction and current implementation. Use the images as guidance, not literal specifications.

## 3. Shared visual language

- **Silhouette first:** use recognizable large shapes, strong poses and clear negative space. Design for gameplay sprite size, not just close-up renders.
- **Confident ink:** dark, relatively clean outer contours with varied weight; lighter or thinner interior lines to describe form. Avoid heavy uniform outlines on every edge. Deep navy, charcoal or locally tinted dark ink can replace pure black.
- **Graphic color blocks:** favor flat base colors, two or three readable lighting bands and deliberately shaped shadows. Reserve smooth gradients for atmospheric depth, soft light and selected effects.
- **Controlled illustration texture:** use hand-painted marks, subtle hatching, halftones or dry-brush accents to describe surfaces and shadow transitions. Keep large shapes clean; avoid noisy texture overlays that erase the cel-shaded look.
- **Expressive but mature:** moderately exaggerated anatomy, simplified forms and purposeful asymmetry. Avoid excessively sharp spikes, aggressive expressions on every character, gratuitous ornamentation or overly rounded toy-like forms.
- **Depth through composition:** overlap forms, use atmospheric perspective, foreground framing and distinct midground silhouettes. Do not flatten the entire world into a single plane merely because the characters are sprites.

## 4. Color, lighting and mood

See [Color direction and elemental families](COLOR_DIRECTION.md) for comic shading, combat readability, palette studies and the order of the color audit.

Color should be rich and lively without becoming oversaturated. Previous iterations were either dominated by purple, too intensely saturated, or so muted that the adventure felt dull. The desired balance is **moderately saturated local colors, clear warm–cool relationships and concentrated vivid accents**.

- Establish a scene-specific base palette using natural material colors. Preserve material identity under colored lights instead of applying a global monochromatic tint.
- Keep enough midtone information to read characters and environments. Dark areas should have a designed silhouette and meaningful color, not crush into featureless black.
- Concentrate the strongest saturation and luminance around magic, important environmental features, character accents and combat feedback. A brightly lit scene is acceptable if the color hierarchy is controlled.
- Use colored shadow and highlight families, a consistent key-light direction and selective rim light. Prefer shaped, illustrated highlights to glossy physically realistic reflections.
- Give different biomes their own color identities. The menu suggests a varied elemental world, not a universal blue/purple palette.

Illustrative Crystal Cave starting palette (not locked color values):

| Role | Example | Hex |
| --- | --- | --- |
| Deep contour / cave recess | Blue charcoal | `#182835` |
| Base stone | Slate blue-gray | `#536875` |
| Secondary stone | Warm gray-brown | `#877B6B` |
| Reflected water light | Deep teal | `#267D87` |
| Crystal midtone | Clear turquoise | `#42C1D0` |
| Crystal highlight | Pale aqua | `#B9F4F1` |
| Local warm highlight | Muted honey | `#D2A465` |
| Natural accent | Olive/moss | `#778B55` |
| Rare magical accent | Violet | `#9874CB` |

These are exploratory swatches; tune them using actual in-game lighting and composition. Do not apply them as a global palette to all biomes.

## 5. Characters and evolutions

Characters are intended to be authored or imported as rigged 3D models in Blender, stylized with NPR (non-photorealistic rendering) techniques and rendered into transparent 2D animation frames for the game. Their presentation should feel like coherent comic illustrations rather than raw 3D renders.

Prioritize readable anatomy and gesture. Simplify fur into a few larger graphic clumps, armor into clear overlapping plates, cloth into purposeful folds, and faces into expressive shapes. Preserve the creature's identity, colors and evolution progression. Rework visual complexity before adding more spikes or ornaments to indicate power.

Representative existing assets:

| Creature | Preserve / emphasize |
| --- | --- |
| Beastkin | Blue-gray fur, amber eyes, wrapped forearms, muscular wolf-like silhouette. Expressive and athletic, not relentlessly snarling. |
| Skeleton | Worn bone, cyan eyes, modest armor, sword and shield. Graphic, readable joint shapes and an adventurous fantasy aesthetic. |
| Lycan | Brown fur, orange markings, elongated claws and stronger evolved silhouette. Use posture and scale to show power rather than excessive spikes. |
| Lich | Skeletal face, dark robe, staff and violet magic. Elegant silhouette; reserve detailed ornament for meaningful design features. |

Use current source sprites, concept art and character definitions as the source of identity. The generated concept board may contain invented accessories or exaggerated details; do not treat them as approved redesigns.

Animations should feel smooth, expressive and responsive. Use clear anticipation, strong action poses, readable follow-through and restrained secondary motion (fur, cloth and tails). Coordinate with the existing action and skill phase systems. Reusable animation loops should be considered where the game needs variable windup or active durations. The gameplay simulation, not the source animation length, determines timing.

## 6. Environments and arenas

**DuneCrawl-inspired illustrated 3D** is the primary environmental technique. Use true 3D geometry for silhouettes, spatial depth, parallax and lighting, with hand-illustrated textures and selectively inked edges. The result should resemble a drawn fantasy environment that happens to occupy real space.

Build scenery from a small number of intentionally designed large forms. Use hand-painted or projected textures, controlled shading bands, selective hatching/halftone shadows and restrained surface detail. Use foreground, midground and background layers to create scale and depth. Give each arena a memorable visual focal point outside the combat area.

### Crystal Cave

The Crystal Cave is a natural underground cavern, not a Greek temple or a Hades-inspired ruin. Explore layered rock formations, stalactites, crystal clusters, reflecting pools, small underground waterfalls, luminous mineral veins and sparse moss or cave vegetation where appropriate. A distant crystal formation or water-lit chamber can supply a memorable visual destination. Avoid statues, monumental arches, banners and imported architecture unless justified by established world lore and explicitly approved.

Use deep slate and blue-green recesses, cyan crystal reflections and warmer local stone tones. Purple crystals are an occasional accent, not a full-scene wash. Make the cave feel magical and intriguing, not oppressive. Keep the arena floor calmer than the surrounding environment, so characters and skill effects are the dominant foreground information.

At the time of the earlier repository inspection, the battlefield uses an **8-column × 4-row** grid, with player and enemy halves, true 3D panel geometry, a perspective scene camera and depth-scaled sprites. Verify these values against `Battlefield.java`, `SceneCamera.java`, `GameEnvironment.java` and the current branch before making assets. The rendered concept is not an authoritative camera or grid diagram.

Preserve panel boundaries, occupancy readability, foot anchors, character facing, elemental panel states and valid world-space positions. Avoid decor obstructing active tiles. Keep environment geometry and runtime materials compatible with the existing theme, lighting and asset-loading systems. The game's perspective camera is distinct from the character sprite baking camera; do not replace the game camera with an orthographic one solely because sprites are baked orthographically.

### Environment authoring and review

Follow the [Blender workflow](../art/blender/README.md). Use Hades and Hades II as loose references for silhouettes, deliberate shadow shapes, selective linework and readable value groups. Judge each asset under simple directional light before adding effects.

| Feature | Blender source | Planned libGDX responsibility |
| --- | --- | --- |
| Stone, terrain and foliage | Silhouette, fracture planes, chips, UVs, base colors, permanent painted details and leaf shapes | Directional shading, contact shadows, ambient occlusion and foliage motion |
| Crystals and fungi | Facets, clean normals, mineral variation, cap markings and material boundaries | View-dependent sheen, Fresnel response, emissive accents, local illumination and optional bloom |
| Water | One simple surface with a named water material, shoreline, basin and any waterfall path | Ripples, reflection, refraction, depth color, foam and spray |
| Scene | Composition, depth, selective permanent ink details and preview lights | Consistent outlines, final light and shadow, fog, particles and color grading |

Keep light-dependent effects out of asset geometry and base color. Avoid painted reflection streaks, detached highlights, glow meshes, static ripple strips and isolated warm rock faces that mimic illumination. Use neutral preview lighting to reveal form. Treat runtime features above as proposals requiring separate implementation and validation.

During first-pass review, show one standalone crystal, one cluster, one rock formation, one mushroom, one vegetation patch, one flower and one water feature. The cluster may reuse the crystal internally. Shape the surrounding cave as continuous terrain. Defer repeated placements until the individual designs are approved.

Have an independent reviewing agent inspect the actual render against this document and the loose reference. Review silhouette, material quality, contacts, palette, negative space and gameplay readability. Address findings and recheck before presentation. Distinguish a panel overlay from full in-engine validation.

## 7. Combat VFX: animated ink illustrations

Effects should look like moving comic illustrations: flat shaded flame and smoke shapes, clear graphic energy cores, tapered trails, angular or curved motion marks, stylized debris and selective dark contours. Luminous elements need not have the same outline as solid characters. Use glow sparingly to accent an already readable shape rather than substitute for one.

Make each element recognizable by shape, motion and value as well as color: fire uses licking tapered forms and embers; ice uses crystalline facets, shards and curling cold mist; lightning uses abrupt branching strokes; mana uses cohesive ribbons, angular glints and dust; dark magic can use folding shapes and negative space. Avoid relying exclusively on hue to distinguish skills.

### Existing skill examples

| Skill | Visual direction | Suggested production approach |
| --- | --- | --- |
| Fire Blast | Compact flame silhouette, tapered trail, distinct graphic impact and fading embers. | Projectile sprite, anchored continuous trail and impact burst. |
| Ice Beam | Flat, directional core with layered angular frost shapes and cold wisps along its length. | Animated beam quad plus span-distributed mist and shards. |
| Flame Claw | Expressive curved claw arcs, readable impact shape and brief spark fragments. | Animated slash spritesheet plus impact particles. The number of arcs is visual, not a change to hit count. |
| Shield | Thin, angular mana boundary with four pointed corners; wisps converge to form it and disperse as mana dust. | Explore a shader-driven barrier with controlled opacity and phase parameters; add directed particle emitters as appropriate. This is a proposed visual treatment of the existing shield, not a claim that the current shader is square. |
| Frost Trap | A clearly bounded illustrated ice coating with graphic fracture lines and shallow rolling frost fog. | Tile-aligned ground shader and active mist emitters, fading with the existing effect lifecycle. |

Use the existing skill visual and particle systems rather than pre-rendering every complete effect. Prior repository inspection found support for continuous and burst emission, delays, directional movement, speed/lifetime/size ranges, acceleration, drag, texture cycling, color interpolation, stretching, additive blending and moving anchors. Inspect the current `EmitterSpec`, `ParticleEngine`, `Vfx`, `SkillVisual` implementations and shaders before selecting an approach.

Author reusable transparent textures for ink wisps, flame tongues, smoke curls, sparks, shards and slash shapes. Combine sprite sequences for deliberately shaped primary motion, runtime particles for variation, and shaders for dynamic surfaces, distortion or phase-controlled transitions. Use the appropriate render layers and world anchors for ground, projectile, beam and aura effects.

Where appropriate, synchronize anticipation, active visuals, impact and dissipation with existing skill triggers and phases. Do not introduce new attack mechanics, hitboxes, status effects, animation timings or additional visual lifecycle APIs just to match the reference. A visual afterimage may linger only if it remains distinguishable from an active hazard.

## 8. Blender and asset production approach

Use the installed Blender skills, MCP and headless Blender CLI as available. Favor reusable, parameterized tooling, non-destructive source changes and repeatable render/export settings. The following are techniques to evaluate, not mandatory implementations:

| Area | Candidate technique |
| --- | --- |
| Character shading | Eevee toon ramps / Shader to RGB where supported, or another controlled NPR lighting solution. Test two or three tones and consistent rim highlights. |
| Character outlines | Inverted hull, Freestyle or Grease Pencil/Line Art; compare silhouette fidelity, internal lines, small-sprite readability and frame-to-frame stability. |
| Environment surfaces | UV-painted or camera-projected textures on suitable geometry; bake/project drawn contours and graphic shading as appropriate to the runtime renderer. Avoid relying on unsupported Blender-only shader features in exported models. |
| Graphic textures | Hand-authored marks, subtle halftone or hatch textures; ensure they do not shimmer or become noise at gameplay scale. |
| Sprite rendering | Standardized orthographic bake camera, matching game facing, transparent output, stable lighting and consistent foot pivot. Confirm export conventions against actual assets. |
| Runtime VFX | Small reusable texture assets, animated sheets, emitters and shader parameters integrated with existing render paths. |

Keep original Blender files, rigs, textures and generated runtime sprites conceptually separate. Establish a reusable rendering studio with shared camera, lighting, materials, scale and export scripts after validating a representative model. Preserve source files and existing game assets; work in copies or isolated experimental paths before replacing production assets.

Render representative poses and animations, inspect at actual gameplay size, and compare against existing assets. Test the same character under several lighting conditions. Do not decide global outline width, camera angles, texture resolution, shader thresholds, sprite sampling rates, atlas packing or gamma/color-management settings before these tests. Document validated settings in a separate asset-pipeline specification.

## 9. Agent workflow and acceptance criteria

Before asset work, read this document, current project instructions, relevant specs and source implementations; inspect reference images and relevant existing assets. Select relevant installed Blender skills. Establish intended output and test scope before creating or modifying assets. Reuse the existing game systems and conventions rather than inventing parallel architectures. Keep experiments reversible and avoid overwriting source or runtime assets without approval.

Review every representative asset in Blender **and in the game at its intended screen size**. A result is ready for review when:

- [ ] It feels adventurous, magical and expressive rather than grim, grotesque or silly.
- [ ] It has a recognizable comic-toon silhouette, confident contours and deliberate cel-shaded color shapes.
- [ ] The color palette is lively yet controlled, without a global purple cast, excessive saturation or lifeless desaturation.
- [ ] Character identity and evolution progression are recognizable from existing assets.
- [ ] The environment reads as an illustrated 3D location belonging to Evoforce, not another game's setting.
- [ ] Characters, grid cells, skill trajectories, target areas and active effects remain readable at gameplay scale.
- [ ] VFX use cohesive illustrated motion, shape, timing and color rather than generic glow alone.
- [ ] The asset uses compatible render, animation and particle systems and can be regenerated consistently.
- [ ] The work preserves source files and does not accidentally change gameplay behavior.

Start by validating one Beastkin or Skeleton idle/attack animation, one Crystal Cave scene section and one representative skill effect. Compare those together before scaling the pipeline to all creatures and arenas. If results deviate from the visual direction, adjust the experimental asset or propose a documented change; do not silently redefine the global style.

## 10. Status and open decisions

**Established preferences:** illustrated comic-toon HD-2D; moderately stylized creatures; ink outlines; graphic cel shading; DuneCrawl-inspired 3D environments; animated ink-style VFX; varied and inviting elemental fantasy atmosphere; controlled but not muted color; Crystal Cave as a natural cavern.

**Provisional:** exact visual identity of the generated board, palette values, line weights, texture density, model proportions, camera settings, material parameters, lighting configurations, export formats and technical VFX recipes. These require in-engine evaluation and user approval before they become production standards.

### Suggested `AGENTS.md` reference

```markdown
## Art direction and asset development

Before working on Blender models, animation, environments, materials, shaders,
VFX or asset tooling, read `artReferences/ART_DIRECTION.md` and inspect its local visual
references. Use relevant installed Blender skills and existing game systems.
Treat concept images as provisional guidance, not gameplay specifications.
Preserve source assets, validate output in-game, and do not lock global art
or pipeline settings without approval.
```
