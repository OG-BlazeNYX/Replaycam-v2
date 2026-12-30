# ReplayCam 0.5.0 (Minecraft 1.21.11, Fabric)

Everything is in the Esc (pause) menu, left side.

1. Start Recording, play, Stop Recording.
2. Enter Cinematics, click a clip. Fly with WASD / Space / Shift, Ctrl = faster.
3. Record Cinematic (restarts the clip and records your camera), then Stop Cinematic.
4. Export > Cinematic Clips (your camera, shader, sound, skins) or Recorded Clips (your own view, sound, skins).

Export Settings: 1080p / 2K / 4K, 30 / 60 / 120 FPS, up to 32 chunks, slow motion, FOV, shader.
Shaders: install Iris, put packs in .minecraft/shaderpacks, pick one in the Shaders menu.
They are turned on only while exporting, and your old setting is restored afterwards.
Output: an MP4 is saved in the game root (the folder that holds mods/), named replaycam-clip-<time>.mp4 or replaycam-cinematic-<time>.mp4.
The PNG frames stay in .minecraft/replaycam/frames-.../ and you can delete them.
The MP4 is video only for now. No ffmpeg is needed.

## Limits
- A clip must be opened in the same world or server and dimension it was recorded in.
- Terrain comes from the live world. On a server you only get as many chunks as the server sends,
  and they load around your player, not around the flying camera.
- Only entities and block changes your client received are recorded (small range at 2 chunks).
- Ghost players have empty hands and no armor. Particles, music, looping sounds and chest contents are not recorded.
- Record new clips to get sound and saved skins; older clips have neither saved.
- Limb animations and water run on game time, so they can look fast in the exported video.
