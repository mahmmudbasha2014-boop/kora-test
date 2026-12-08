# IN GOAL 3D — Godot prototype

Football match prototype for Android, built in Godot 4.7.2 (GL Compatibility renderer).
This is the successor to the first Java/OpenGL prototype in `../game/`.

## What it is

- 11 v 11 match, 3-minute match (two 90-second halves)
- Touch controls: virtual joystick (move), `باص` (pass), `شوت` (shoot)
- Player models built from primitives with kits, run cycle and kick animation
- Stadium: striped pitch with full markings, goals with nets, stands, crowd, floodlight towers
- Scoreboard, clock, Arabic commentary line, full-time panel with a rematch button
- Sound: crowd ambience loop, kick, whistle, cheer, post — all generated procedurally (no paid assets)
- Simple AI: two pressers per team, carrier drives at goal, keeper works the line

## Files

| file | role |
| --- | --- |
| `project.godot` | engine config, landscape, GL compatibility |
| `main.tscn` / `main.gd` | builds stadium, players, ball, camera, audio, HUD; runs the match |
| `match.gd` | the whole simulation (pure logic, no rendering) |
| `player.gd` | footballer model + animation |
| `hud.gd` | touch HUD, scoreboard, result panel |
| `sfx/*.wav` | procedurally generated sounds |
| `test_sim.gd`, `test_sim2.gd`, `test_sim3.gd` | headless match simulations (goals, AI behaviour) |
| `ci_export.sh` | exports the APK with a throwaway CI keystore |
| `emulator_test.sh` | installs on the emulator, plays, captures screenshots + video |
| `get_godot.sh` | downloads the engine and export templates |

## Local build

```bash
export ANDROID_HOME=/path/to/android-sdk
export JAVA_HOME=/path/to/jdk17
godot --headless --path . --import
godot --headless --path . --export-release "Android" build/goal.apk
```

Release signing uses the same keystore as the Kora app, so both install side by side under
`app.mahmoud.goal` (versionCode 2).

## Headless simulation tests

```bash
godot --headless --path . --script res://test_sim2.gd   # bot plays: proves goals + score changes
godot --headless --path . --script res://test_sim3.gd   # home idle: proves the away AI attacks and shoots
```
