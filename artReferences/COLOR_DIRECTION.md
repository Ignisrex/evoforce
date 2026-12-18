# EvoForce color direction and elemental families

Working companion to [Art direction](ART_DIRECTION.md), especially sections 3, 4 and 7. The swatches below are candidates for in-game studies. They describe intended screen colors in sRGB. The current game remains the baseline for comparison.

**Creative aim** — An adventurous elemental fantasy illustrated in ink, seen through the precise instruments of the Neural Link OS. The world invites exploration. Combat makes the next decision clear. The interface helps the player act on it.

## 1. Compose the whole frame

Use **hue for identity, light and dark for readability, and saturation for emphasis**. Shape, position and motion must carry meaning when colors converge.

Start a quiet environment with a large family of local material colors, a smaller supporting family and a few vivid accents. A rough 60/30/10 split can help with an early thumbnail. Leave room for skills, warnings and the HUD to become the brightest or most saturated marks in play.

| Moment | First read | Second read | What recedes |
| --- | --- | --- | --- |
| Entering an arena | Landmark and playable area | Material and biome details | Small particles and surface texture |
| Moving in combat | Occupied cells, immediate danger and legal space | Ownership and persistent terrain | Scenic glow and idle effects |
| Attack or parry | Threat footprint, contact and timing | Element and outcome | Trails, distant detail and decorative flashes |
| Staging | Current focus and projected cost | Queue order, effects and explanations | Battlefield and passive frames |
| Confirmation | Consequence and selected action | Alternative action | All previous layers |

An impact may briefly take center stage. It must leave the next threat visible. Persistent features get quieter as their number or screen coverage increases.

## 2. Make the comic style visible in color

Design each important silhouette as a small ink illustration. Test the flat colors and shadow shapes with bloom and particles off. The image should still read at the gameplay camera distance.

- **Ink.** Give the silhouette a confident dark edge. Use thinner, broken interior marks where planes meet or forms overlap. Favor plum on mushrooms, blue-black on rock, deep teal on leaves and red-brown on fire. Save the deepest ink for contacts, occlusion and major separations.
- **Fills.** Group faces into two or three clear lighting bands. One broad shadow shape often describes a curved leaf better than a different shade on every polygon. Keep broad interior areas quiet.
- **Hue shifts.** Move shadow and light toward neighboring hues. A pink cap can turn plum underneath and peach at its crown. Green foliage can turn blue-green in shade and yellow-green at its tips.
- **Print texture.** Confine hatching, stipple and halftone to selected shadow planes. Check for shimmer at 720p. Leave text, target boundaries and small skill glyphs clear.
- **Action.** Draw the anticipation, contact and release as distinct shapes. A tapered ink silhouette, a small bright cut at contact and a broken trailing edge should tell the action even in three still frames. Keep speed marks local to the action.
- **Light.** Give specular cuts a reason to exist in the face orientation and light direction. Reserve gradients for atmosphere, reflected light and soft falloff. Avoid painted-on crystal sheen and uniform luminous outlines.

Blender owns silhouette, local material colors, broad planes and intentional surface markings. Runtime rendering owns changing light, view-dependent highlights, water motion, contours, emissive response and combat feedback. Check the composite before baking extra contrast into an asset. Follow the existing [production approach](ART_DIRECTION.md#8-blender-and-asset-production-approach).

## 3. Keep the world varied and the board dependable

Use the [menu painting](../assets/mainmenu_background.png) as the emotional reference. Its dark foreground, warm and cool regions, and illuminated path make the destination legible. Give each biome a distinct temperature balance while keeping gameplay cues recognizable.

In the Crystal Cave, keep slate and blue charcoal dominant, water teal and crystal highlights turquoise. Introduce warmth through mineral gray-browns, olive leaves and restrained honey reflections. Keep the pink-violet mushroom and flower as scarce accents. Choose one luminous crystal group as the landmark. Let secondary groups rely more on facets and reflected light. Recheck the effect when props repeat.

For the board, study a stone surface with restrained blue and red tints, clearer ownership seams and different edge motifs. Keep the ownership mark visible under special terrain. Compare the front and rear rows under identical light. A bright front tile can look selected even when it is idle. A terrain effect must leave both the cell boundary and an incoming attack readable.

| Board study | Shadow | Surface | Lit plane | Ownership mark |
| --- | --- | --- | --- | --- |
| Player | `#172333` | `#293E58` | `#3D5875` | `#589DFF` |
| Opponent | `#302029` | `#50323D` | `#704655` | `#FA7181` |

Compare this proposal with the current board after the element and UI studies. Use both boards to stress-test effects before settling on ownership colors.

## 4. Elemental color families

An element should be recognizable in a card icon, a floor effect, a flying attack and the last few particles after impact. Share a characteristic body color and shape across those scales. Vary the area of light, edge weight and motion with the job each effect performs.

### Gameplay families

These rows cover the current [Element enum](../core/src/main/java/com/silverignis/skills/elements/Element.java). Neutral supplies a fallback for `NONE`. Individual skills can have a distinct visual motif.

| Family | Shadow | Body | Highlight | Ink silhouette and movement |
| --- | --- | --- | --- | --- |
| Fire | `#8E271D` | `#FF682E` | `#FFE49A` | Tapered tongues that break into rising embers |
| Ice | `#296699` | `#64CEFF` | `#E1FAFF` | Angular wedges, crisp fracture cuts and curling mist |
| Lightning | `#A76D16` | `#FFD83D` | `#FFFBD2` | Abrupt forks, uneven gaps and short stepped bursts |
| Nature | `#205B42` | `#43C783` | `#B9F599` | Leaf pairs, curved stems and outward growth |
| Poison | `#485923` | `#ACD83E` | `#E5FF7C` | Irregular pools, hollow bubbles and collapsing edges |
| Dark | `#190F29` | `#934FE5` | `#D5AEFF` | Ink-black negative space with a violet rim folding inward |
| Neutral | `#52566B` | `#BCC4D4` | `#FFFFFF` | Clean physical cuts, blunt contact shapes and short debris |

### Related visual families

| Motif | Shadow | Body | Highlight | Shape and use |
| --- | --- | --- | --- | --- |
| Wind | `#367D80` | `#8EE6CD` | `#EBFFFA` | Open crescents and flowing ribbons with clear gaps |
| Mana | `#284AB2` | `#558DFF` | `#A3CAFF` | Cohesive streams, angular glints and measured pulses |

Wind Strike currently uses `Element.NONE`. Keep its airy silhouette without changing combat classification. Mana has its own resource semantics. Keep guard recognizable through steel-blue segmented geometry and environmental crystals through static turquoise facets.

### Translate a family into play

| Representation | Treatment | Fire example |
| --- | --- | --- |
| Card or small icon | Clear outer contour, broad body and one cut of light | Orange flame with a pale hooked center |
| Persistent terrain | Shadow and body dominate, limited peaks, legible seams | Low red-orange tongues with intermittent sparks |
| Incoming threat | Keep the targeting shape readable across elements and teams | Distinct footprint under the tapered flame |
| Active skill | Strong directional mass and clean leading edge | Orange jet, dark broken contour, thin hot core |
| Impact | Brief contrast peak localized to contact | Yellow-white cut inside a red-orange burst |
| Dissipation | Reduce coverage and brightness as the silhouette breaks up | Sparse red embers cooling into the background |

For Dark, let the center swallow light and concentrate contrast on the rim. For Poison, keep violet contamination secondary so it cannot overtake the acid-green body. Keep ice nearly white only on fracture edges. Preserve a readable shape when a lightning icon sits inside a gold focus frame.

**Study collisions in pairs.** Put Nature beside Poison, Ice over crystals and water, Fire over enemy territory, Lightning beside focus gold, and Dark beside violet debt. Repeat each in grayscale. A player should be able to identify the effect, ownership and current action without consulting a color legend.

## 5. Interface color and feel

Preserve the dark instruments and precise typography of the Neural Link OS. Carry the comic style through cropped card illustrations, decisive corners, grouped shadows and short graphic feedback. Keep body text and meter interiors clean. A passive frame should be quieter than a live decision.

Review against the latest [battle UI implementation notes](../docs/EvoForce_Battle_UI_Refactor.md) and [UiTheme](../core/src/main/java/com/silverignis/ui/theme/UiTheme.java). During the UI pass, compare these roles in the same frame.

| Role | Proposed treatment | Supporting cue |
| --- | --- | --- |
| Current focus | Bright gold `#FFD81D` | Distinct moving corners or cursor |
| Already staged | Muted gold `#B79C59` | Slot number and execution order |
| Keyword | Warm amber `#EBC680` | Consistent type treatment |
| Interface structure | Slate surfaces, restrained cyan | Panel grouping and alignment |
| Mana | Blue fill `#3D8BFF`, lighter text `#71B5FF` | Amount, segments and explicit MP label |
| Debt | Violet `#C497FF` | Amount and repayment wording |
| Critical health | Coral `#FF6471` | Remaining length, number and critical label |
| Recovery | Mint `#66F4C5` | Directional fill or positive marker |

Protect the staging forecast. The current segmented preview uses cyan for retained mana, blue for cost and violet for projected debt. Compare it with the committed battle state. Keep Overheat and Surge predictions distinct from elemental artwork and cursor focus. A card can display all three kinds of information at once.

Review the menu, staging, battle HUD, rewards and defeat screen as a sequence. Test one focus convention across screens. Let the painting carry the menu's sense of wonder, give rewards a warmer celebratory accent, and let defeat settle into subdued indigo with a visible route forward. Evaluate animation, glow duration and background motion alongside the swatches.

## 6. Work order and review evidence

### First, audit the current game

1. Record the revision, relevant working-tree changes, resolution, camera, antialiasing and animation moment. Use fresh captures for the evolving UI. Exclude placeholder monster artwork from palette judgments.
2. Trace a known swatch through Blender, GLB materials, texture decoding, shader math, lighting, fog, blending and framebuffer output. Compare it with a flat UI swatch. Check for missing or repeated color conversions before adjusting source art.
3. Inventory the skill catalog, `skills/visuals`, status visuals, `particles/Vfx.java`, panel surfaces, card art and shader constants under `assets/{skills,panels,ui}/shaders`. Record shared tints, embedded artwork, hard-coded colors and intentional exceptions.
4. Capture idle, anticipation, impact and recovery on both sides of the board. Compare a quiet frame with a busy one. Record a row per issue using the fields below.

| Family and skill | Source and rendering path | Background and phase | Observed conflict | Proposed change | Evidence after retest |
| --- | --- | --- | --- | --- | --- |
| Fire / Flame Torrent | Beam, particles and fire terrain | Enemy fire panel during contact | Check whether persistent peaks hide the hit | Test a smaller hot area on terrain | Pending |

### Second, implement the elemental families

Start with Fire and Ice as warm and cool examples. Follow one skill from icon through terrain, casting, impact and particles wherever those representations exist. Compare against the original captures before extending the approach to the remaining families.

Keep shared color roles in the rendering layer. Reuse them in particle tints and shader inputs where appropriate. Preserve authored texture detail and deliberate skill exceptions. Review gameplay classifications separately. A palette adjustment should leave damage, timing and elemental interactions unchanged.

### Third, review UI color and feel

Capture the same hand with focus moving between cards, stacks, details and confirmation. Include a discounted skill, projected debt, a triggered card effect and a disabled choice. Check combat with low health, guard pressure and active status effects. Then compare navigation through the main menu and rewards.

### Acceptance checks for each pass

- [ ] At 720p and 1080p the ink silhouette, major light bands and intended focal point survive at game size.
- [ ] Grayscale, thumbnail and color-vision simulations preserve focus, territory, danger and element distinctions through redundant cues.
- [ ] Ordinary important text targets at least 4.5:1 contrast and large text at least 3:1 against the actual composited background. Check the brightest animated frame as well as idle.
- [ ] A live attack reads over matching terrain. The next threat remains visible during impact. Repeated scenery stays subordinate.
- [ ] Compare the cave with a warm and a bright background study. Save paired captures and record remaining exceptions before promoting candidate colors into the production palette.

Accessibility references include [Xbox guideline 102 on contrast](https://learn.microsoft.com/en-us/xbox/accessibility/xbox-accessibility-guidelines/102) and [guideline 103 on additional cues](https://learn.microsoft.com/en-us/xbox/accessibility/xbox-accessibility-guidelines/103).
