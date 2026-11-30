from pathlib import Path
root=Path(".")
java=list(root.rglob("FiwBlockDash.java")); arenas=list(root.rglob("DashArena.java"))
if len(java)!=1 or len(arenas)!=1: raise SystemExit("Expected one main and arena source")
p=java[0]; s=p.read_text()
needle='                .then(class_2170.method_9247("start")'
cmd='''                .then(class_2170.method_9247("custom")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("pattern", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                if (!arena.setCustomWallPattern(StringArgumentType.getString(ctx, "pattern"))) {
                                    throw new SimpleCommandExceptionType(class_2561.method_43470("Diseño inválido: filas de 9 bits separadas por /; 1=concreto, 0=hueco; máximo 8 filas.")).create();
                                }
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Pared personalizada guardada."), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("customclear")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .executes(ctx -> {
                            get(StringArgumentType.getString(ctx, "id")).customWallPattern = null;
                            ctx.getSource().method_9226(() -> class_2561.method_43470("Paredes aleatorias restauradas."), false);
                            return Command.SINGLE_SUCCESS;
                        })))
'''
if needle not in s: raise SystemExit("Main command insertion point not found")
s=s.replace(needle,cmd+needle,1);p.write_text(s)
p=arenas[0]; s=p.read_text()
field='    double pushStrength = 0.16;'
if "String customWallPattern;" not in s: s=s.replace(field,field+"\n    String customWallPattern;")
start=s.index("    private void spawnWall() {")
end=s.index("    private class_2680 palette(int index)",start)
method='''    private void spawnWall() {
        class_5819 random = world.method_8409();
        List<class_8115> blocks = new ArrayList<>();
        List<PlatformTile> platforms = new ArrayList<>();
        List<class_8115> hazards = new ArrayList<>();
        class_243 base = end.method_1020(side.method_1021((width - 1) / 2.0));
        int paletteIndex = random.method_43048(8);
        class_2680 primary = palette(paletteIndex);
        class_2680 accent = palette((paletteIndex + 3) % 8);
        class_2680 detail = palette((paletteIndex + 5) % 8);
        if (customWallPattern != null) {
            addCustomWall(blocks, hazards, base, primary);
        } else {
            int pattern = random.method_43048(20);
            int gap = Math.min(openingWidth, Math.max(2, width - 1));
            int gapStart = random.method_43048(Math.max(1, width - gap + 1));
            addStyledWall(blocks, hazards, base, primary, accent, detail, wallHeight, gapStart, gap, pattern);
        }
        if (!blocks.isEmpty()) walls.add(new Wall(blocks, platforms, hazards, end, world));
    }

    boolean setCustomWallPattern(String pattern) {
        String[] rows = pattern.split("/", -1);
        if (rows.length < 1 || rows.length > 8) return false;
        for (String row : rows) {
            if (row.length() != 9 || !row.matches("[01]{9}")) return false;
            if (row.chars().allMatch(ch -> ch == '0') || row.chars().allMatch(ch -> ch == '1')) return false;
        }
        customWallPattern = String.join("/", rows);
        return true;
    }

    private void addCustomWall(List<class_8115> blocks, List<class_8115> hazards, class_243 base, class_2680 state) {
        String[] rows = customWallPattern.split("/");
        for (int row = 0; row < rows.length; row++) {
            for (int lane = 0; lane < 9; lane++) {
                if (rows[row].charAt(lane) != '1') continue;
                class_243 pos = base.method_1019(side.method_1021(lane)).method_1031(0, rows.length - 1 - row, 0);
                addDisplay(blocks, pos, state);
                hazards.add(blocks.get(blocks.size() - 1));
            }
        }
    }

'''
s=s[:start]+method+s[end:]
p.write_text(s)
print("Added custom wall command and validated 9x8 patterns.")
