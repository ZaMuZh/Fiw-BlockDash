from pathlib import Path
import re
root=Path(".")
java=list(root.rglob("FiwBlockDash.java"))
arena=list(root.rglob("DashArena.java"))
if len(java)!=1 or len(arena)!=1: raise SystemExit(f"source files not unique: {java}, {arena}")
p=java[0]; s=p.read_text()
needle='                .then(class_2170.method_9247("start")'
cmd='''                .then(class_2170.method_9247("custom")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("pattern", StringArgumentType.greedyString())
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                String pattern = StringArgumentType.getString(ctx, "pattern");
                                if (!arena.setCustomWallPattern(pattern)) {
                                    throw new SimpleCommandExceptionType(class_2561.method_43470("Diseño inválido: usa filas de 9 caracteres (1=concreto, 0=hueco) separadas por /; máximo 8 filas.")).create();
                                }
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Pared personalizada guardada."), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("customclear")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .executes(ctx -> {
                            get(StringArgumentType.getString(ctx, "id")).customWallPattern = null;
                            ctx.getSource().method_9226(() -> class_2561.method_43470("Se restauraron las paredes aleatorias."), false);
                            return Command.SINGLE_SUCCESS;
                        })))
'''
if needle not in s: raise SystemExit("command insertion point missing")
s=s.replace(needle,cmd+needle,1);p.write_text(s)
p=arena[0]; s=p.read_text()
field='    double pushStrength = 0.16;'
s=s.replace(field,field+'\n    String customWallPattern;')
needle='''        int pattern = random.method_43048(20);
'''
if needle not in s: raise SystemExit("pattern line missing")
s=s.replace(needle,'''        if (customWallPattern != null) {
            addCustomWall(blocks, hazards, base, primary);
        } else {
            int pattern = random.method_43048(20);
            int gap = Math.min(openingWidth, Math.max(2, width - 1));
            int safeGap = random.method_43048(Math.max(1, width - gap + 1));
            addStyledWall(blocks, hazards, base, primary, accent, detail, wallHeight, safeGap, gap, pattern);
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
            String bits = rows[row];
            for (int lane = 0; lane < 9; lane++) {
                if (bits.charAt(lane) != '1') continue;
                class_243 pos = base.method_1019(side.method_1021(lane)).method_1031(0, rows.length - 1 - row, 0);
                addDisplay(blocks, pos, state);
                hazards.add(blocks.get(blocks.size() - 1));
            }
        }
    }

    /*'''
,1)
# The replacement above opens a comment around the old random pattern code; remove old duplicated block safely.
start=s.find('''        int paletteIndex = random.method_43048(16);''')
if start!=-1:
    end=s.find('''    private class_2680 palette(int index)''',start)
    if end==-1: raise SystemExit("end of old spawnWall block missing")
    # Keep palette method, remove stale duplicated body and comment terminator before it.
    s=s[:start]+s[end:]
# Close/remove accidental comment marker left at old section
s=s.replace('''    /*        int paletteIndex = random.method_43048(16);''','''        int paletteIndex = random.method_43048(16);''')
p.write_text(s)
print("Added custom wall command and 9x8 wall pattern support.")
