# Fiw MiniWorld 0.1.0 — prototype
Fabric 1.21.1 / Java 21 / Fabric API / Pehkui 3.8.3 for Fabric. Install on client and server. Remove Puhu for first tests to avoid overlapping scale and placement hooks.
- /give @s fiw_miniworld:miniaturization_potion
- /give @s fiw_miniworld:growth_potion
- /miniworld shrink [player] and /miniworld grow [player] (operator).
- Creative mode: shrink, select an ordinary full-cube block, click on a normal block face or existing miniature to place a 1/64 cube; left click to remove one cell. Full normal terrain is protected from tiny players.
- Sparse, saved per-container block entity with 64^3 addressable positions, maximum 65536 occupied cells in this prototype. Cached voxel collision, compact palette and chunk sync. No display entities. Full cubes only, including supported modded full cubes; no functioning miniature doors, stairs, redstone, furniture, water or other block entities yet.
- Growth is denied if a normal-sized player would intersect blocks. No island restriction yet; no shrinking of Cobblemon.
- Renderer iterates exposed cells; this prototype is for a small test build, not validated at city scale. Actual client gameplay and Cobblemon compatibility require testing.
