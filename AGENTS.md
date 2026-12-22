# Repository Guidelines

## Project Structure

Java/libGDX is the primary version of Evoforce. Make gameplay, rendering, and tooling changes here by default. The Godot experiment is paused. Leave `godot/` and its migration plans alone unless explicitly asked to revisit them.

The playable Java/libGDX game lives in `core/src/main/java/com/silverignis/`. Start with `screens/` for navigation, `screens/state/` for battle flow, `systems/` for simulation, and `skills/` for abilities. Keep desktop startup in `lwjgl3/`. Runtime data, art, and shaders live in `assets/`. Use `tools/` for offline asset generation.

Read `SPEC.md` before changing gameplay or architecture. Update it when behavior, timing, or resource ownership changes. Check the implementation against the relevant design in `docs/`. Prefer the “as built” sections over earlier plans, especially for guard and parry.

## Running TODO

Use [docs/EvoForce_Combat_Todo.md](docs/EvoForce_Combat_Todo.md) for the running TODO, including tuning and playtest follow-ups. Keep the current review list brief. Deferred ideas are options to revisit, not approved work.

## Build and Run

Run the Gradle wrapper from the repository root with the Java 25 toolchain. On Unix, substitute `./gradlew` for `.\gradlew.bat`.

- `.\gradlew.bat lwjgl3:run` launches the desktop game.
- `.\gradlew.bat core:test` runs the JUnit 5 suite.
- `.\gradlew.bat lwjgl3:jar` builds a runnable JAR in `lwjgl3/build/libs/`.

Gradle regenerates `assets/assets.txt`. Never edit it manually.

## Windows Playtest Builds

Run `.\gradlew.bat lwjgl3:packageWinX64` from the repository root with Java 25. Give the user the ZIP at `build/playtest/Evoforce-Windows-x64.zip`. The Gradle task owns this path and replaces the existing file when rebuilding. Reuse the same name without asking for overwrite approval or adding dates, versions or numbered copies.

The archive includes a Java runtime. Playtesters should extract the entire ZIP and run `Evoforce/evoforce.exe`. Keep the runtime and game files together. Keep the console enabled. Ask for the newest `Evoforce-*.log` and any matching `last-crash.log` beside the executable. Read-only installations fall back to `%USERPROFILE%\Evoforce`.

## Coding Conventions

Follow `.editorconfig` with UTF-8, LF, four spaces for Java and two for Gradle. Use PascalCase for classes and lowerCamelCase for methods and fields. Keep shader sources ASCII, including comments.

Strict GLSL drivers can reject a shader for a single non-ASCII character in a comment. Avoid matrix-to-matrix constructors such as `mat3(mat4Value)` on legacy GLSL. Pass three explicit xyz columns instead. Use plain ASCII punctuation and words like `infinity` in shader files, embedded Java shader strings and generated snippets. Check expanded third-party includes before compilation. Run `core:test` after shader changes and cover new assembly paths alongside `ShaderAsciiTest` and `CaveShaderTest`.

- Advance combat at 60 Hz through `PlayState.fixedUpdate` and `Encounter.tick`. Consume one `InputFrame` per tick. Keep per-render updates visual only.
- Route position changes through `MovementSystem`. Use `ActionController` for action timing and interrupts.
- Keep `Skill` definitions immutable and runtime behavior in `SkillInstance` subclasses. The session owns `SkillLibrary` across battles.

## Testing

Mirror production packages under `core/src/test/java/com/silverignis/`. Name JUnit classes `*Test`, such as `ActionControllerTest`. Add deterministic tests for timing boundaries and input buffering. Playtest changes to controls, animation, or rendering.

## Commits and Pull Requests

Follow recent history with a lowercase scope and short summary, e.g. `combat: guard no longer cancels recovery`. Keep commits focused. In pull requests, describe gameplay impact, link relevant tickets, list verification steps, and include screenshots or clips for visual changes.
