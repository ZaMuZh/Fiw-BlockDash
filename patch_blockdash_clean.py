from pathlib import Path
import re

files = list(Path(".").rglob("DashArena.java"))
if len(files) != 1:
    raise SystemExit(f"Expected one DashArena.java, found {files}")
p = files[0]
s = p.read_text()

def replace_once(old, new, label):
    global s
    n = s.count(old)
    if n != 1:
        raise SystemExit(f"{label}: expected one match, got {n}")
    s = s.replace(old, new)

# Keep the wall visuals as display entities only. The previous patch also
# placed real blocks at their positions every tick, causing flicker/overlap.
# This clean patch deliberately does not create physical wall blocks.
replace_once(
    "        travel = start.method_1020(end).method_1029();",
    "        travel = end.method_1020(start).method_1029();",
    "wall travel direction"
)

replace_once(
    "        running = true;\n",
    "        running = true;\n        spawnWall(); // First obstacle appears immediately.\n",
    "initial wall"
)

# Actually use the existing low hurdle pattern on one quarter of spawns.
replace_once(
    "        addStyledWall(blocks, hazards, base, primary, accent, detail, wallHeight, safeGap, gap, pattern);",
    """        if (pattern >= 12) {
            addLowJumpWall(blocks, hazards, base, primary, accent, detail, pattern - 12);
        } else {
            addStyledWall(blocks, hazards, base, primary, accent, detail, wallHeight, safeGap, gap, pattern);
        }""",
    "jump-wall selection"
)

# Replace the old staggered, bypassable 3-block hurdles with one low,
# full-width concrete hurdle: the player must jump it, not walk around it.
pattern = r"(?s)    private void addLowJumpWall\(List<class_8115> blocks, List<class_8115> hazards,.*?\n    }\n\n    private record PlatformTile"
replacement = """    private void addLowJumpWall(List<class_8115> blocks, List<class_8115> hazards,
                                class_243 base, class_2680 primary, class_2680 accent, class_2680 detail,
                                int style) {
        // Variantes de salto: barra simple, doble, alta, triple y secuencias
        // escalonadas. Cada barra ocupa todo el ancho para no poder rodearla.
        int[] depths;
        int[] heights;
        switch (style) {
            case 0 -> { depths = new int[]{1}; heights = new int[]{1}; }                 // salto simple
            case 1 -> { depths = new int[]{1, 5}; heights = new int[]{1, 1}; }           // doble salto
            case 2 -> { depths = new int[]{1}; heights = new int[]{2}; }                 // barra alta
            case 3 -> { depths = new int[]{1, 4, 7}; heights = new int[]{1, 1, 1}; }     // triple salto
            case 4 -> { depths = new int[]{1, 4, 7}; heights = new int[]{1, 2, 1}; }     // escalonada
            case 5 -> { depths = new int[]{1, 2, 3}; heights = new int[]{1, 1, 1}; }     // barra larga
            case 6 -> { depths = new int[]{1, 5}; heights = new int[]{2, 1}; }           // alta + baja
            default -> { depths = new int[]{1, 4, 7, 10}; heights = new int[]{1, 1, 2, 1}; } // combo
        }
        for (int i = 0; i < depths.length; i++) {
            for (int lane = 0; lane < width; lane++) {
                for (int y = 0; y < heights[i]; y++) {
                    class_243 pos = base.method_1019(side.method_1021(lane))
                        .method_1019(travel.method_1021(depths[i])).method_1031(0, y, 0);
                    int before = blocks.size();
                    addDisplay(blocks, pos, primary);
                    if (blocks.size() > before) hazards.add(blocks.get(blocks.size() - 1));
                }
            }
        }
    }

    private record PlatformTile"""
s, n = re.subn(pattern, replacement, s)
if n != 1:
    raise SystemExit(f"low jump wall method: expected one match, got {n}")

# Lane checks must ignore vertical height so a player can jump without being
# incorrectly removed from the arena.
old = """        class_243 fromStart = pos.method_1020(start);
        class_243 line = end.method_1020(start);
        double lengthSq = line.method_1027();
        double t = Math.max(0, Math.min(1, fromStart.method_1026(line) / lengthSq));
        class_243 nearest = start.method_1019(line.method_1021(t));
        return pos.method_1022(nearest) <= width / 2.0;"""
new = """        class_243 fromStart = new class_243(pos.field_1352 - start.field_1352, 0, pos.field_1350 - start.field_1350);
        class_243 line = new class_243(end.field_1352 - start.field_1352, 0, end.field_1350 - start.field_1350);
        double lengthSq = line.method_1027();
        if (lengthSq < 1.0E-6) return false;
        double t = fromStart.method_1026(line) / lengthSq;
        double nearestX = start.field_1352 + line.field_1352 * t;
        double nearestZ = start.field_1350 + line.field_1350 * t;
        double dx = pos.field_1352 - nearestX;
        double dz = pos.field_1350 - nearestZ;
        return dx * dx + dz * dz <= Math.pow(width / 2.0 + 1.0, 2);"""
replace_once(old, new, "horizontal lane check")

p.write_text(s)
print("Patched display-only walls, initial spawn, horizontal lane detection, and full-width jump hurdles.")
