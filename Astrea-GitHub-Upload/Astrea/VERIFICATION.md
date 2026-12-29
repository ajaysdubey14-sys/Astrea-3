# Astrea 0.2.1 verification report

## A. Verified by successful compilation
Nothing against real Forge. `./gradlew` could not download Gradle (site blocked in the build workspace).
Only checked: the Java compiles with `--release 8` against hand-written stand-ins for Minecraft/Forge
(this cannot detect wrong API names), and tests pass for config migration, saving and clamping,
HUD position and search. The workflow file parses as YAML.

## B. Checked by reading the source (not run)
- Right Shift is registered as a Controls keybinding and opens the menu.
- Every sidebar category has a page or opens the HUD editor; search results open the feature.
- Toggles, sliders, choices, colours and text boxes write to the saved config.
- HUD position, scale, opacity, colours and visibility are saved and reloaded.
- Layout at the smallest scaled screen (320x240) calculated by hand.
- Build settings: Essential (Architectury) Loom 0.10.0.+, not ForgeGradle; Gradle 7.6.4 on JDK 17;
  Java 8 toolchain; Forge 1.8.9-11.15.1.2318; MCP stable 22. Plugin and dependency versions match
  those shown in a public 1.8.9 template; repository list and Gradle version were not confirmed.

## C. Needs live Minecraft testing
Right Shift, every page and control, GUI closing, HUD drag, restart persistence, different
resolutions and GUI scales, Fakepixel detection, debug logging.

## Issues found and fixed
| Issue | Fix | File |
|---|---|---|
| Long setting names overlapped controls on small screens | Two-line rows | gui/AstreaGUI.java |
| Long feature titles overlapped Back/Reset | Title trimmed | gui/AstreaGUI.java |
| Server-side world unloads ran client cleanup | Client worlds only | events/WorldEvents.java |
| Debug mode missed sidebar, entities, world and toggle events | Added | events/DebugProbe.java and others |
| Workflow lacked pull requests, clean, jar check, logs | Rewritten | .github/workflows/build.yml |
| Single fallback repository for the build plugin | Added one | settings.gradle.kts |

Version changed to 0.2.1.

## GitHub Actions
Runs on push, pull request and manually. JDK 8 and 17. `./gradlew clean build`, then checks the jar
holds the mod class, mcmod.info and Java 8 bytecode. Uploads `astrea` (jar) and `build-log`.

## Build steps
1. Upload all files to a GitHub repository, including `.github` and `gradle`.
2. Actions > build > Run workflow.
3. Download `astrea`, unzip, put the jar in the Forge 1.8.9 `mods` folder. Remove older Astrea jars.

## Debug logs
`/astrea debug` writes `[debug]` lines to `logs/latest.log` while on Fakepixel. They can contain
player names and private messages; remove those before sharing.
