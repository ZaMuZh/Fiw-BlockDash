# Fiw MiniWorld 0.2.0
Fabric 1.21.1, Java 21, Fabric API, Pehkui 3.8.3. Replace 0.1.0 in both client and server. Existing palette/cell NBT retained; back up worlds before testing.
- Scale remains 1:64, both potions and commands unchanged.
- Cached per-container baked quads, cull occluded faces, batch by render layer, invalidate only on edits/resource reload; cached compressed collision and outline shapes.
- One physical click sends one exact cell address; server validates reach, permissions and target. Holding attack does not repeatedly erase. Doors remove both halves as one door.
- Creative construction: full cubes, stairs (straight), slabs, two-block doors (manual open/close), trapdoors and ladders. Shift-click bypasses door activation. Ladder uses vanilla climbing hook; needs real client playtest.
- No redstone, miniature liquids, functional block entities or automated stair corners yet. Renderer still streams cached visible quads each frame; city-scale FPS not measured.
- /give @s fiw_miniworld:miniaturization_potion
- /give @s fiw_miniworld:growth_potion
- /miniworld shrink [player], /miniworld grow [player]

0.3.0: replace per-frame block-entity renderer with Fabric Renderer API chunk-baked model; immutable cell snapshots, native terrain buffers, cull between containers, preserve texture UVs, native cutout/translucent layers, emissive luminous materials. Existing NBT and all interactions unchanged. Actual FPS and Sodium/Iris compatibility need client testing.

0.3.1: leave the independent Pehkui flight multiplier at 1 on resize; base motion still applies. Creative flight needs real-client testing. Existing tiny players can use /scale set pehkui:flight 1 @s or shrink again.
