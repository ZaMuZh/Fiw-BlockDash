from pathlib import Path
import re
root=Path(".")
main=list(root.rglob("FiwBlockDash.java")); arenas=list(root.rglob("DashArena.java"))
if len(main)!=1 or len(arenas)!=1: raise SystemExit("Expected main and arena Java files")
p=main[0]; s=p.read_text()
# Imports for config persistence
s=s.replace("import net.fabricmc.api.ModInitializer;","import net.fabricmc.api.ModInitializer;\nimport net.fabricmc.loader.api.FabricLoader;\nimport net.minecraft.class_3218;\nimport net.minecraft.class_243;")
s=s.replace("import java.util.Locale;","import java.util.Locale;\nimport java.io.IOException;\nimport java.nio.file.Files;\nimport java.nio.file.Path;\nimport java.util.Properties;")
# static properties
marker="    private static final Map<String, DashArena> ARENAS = new ConcurrentHashMap<>();"
s=s.replace(marker,marker+"\n    private static final Properties SAVED = new Properties();\n    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve(\"fiw-blockdash.properties\");")
s=s.replace("    public void onInitialize() {\n        LOGGER.info", "    public void onInitialize() {\n        loadSavedConfig();\n        LOGGER.info")
s=s.replace('''                            ARENAS.put(id, new DashArena(id));''','''                            if (ARENAS.containsKey(id)) {
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Esa arena ya existe; no se ha reiniciado."), false);
                                return Command.SINGLE_SUCCESS;
                            }
                            DashArena created = new DashArena(id);
                            applySavedConfig(created, ctx.getSource().method_9225());
                            ARENAS.put(id, created);''')
# Save after individual settings assignments
patterns=[
('get(StringArgumentType.getString(ctx, "id")).width = IntegerArgumentType.getInteger(ctx, "blocks");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.width = IntegerArgumentType.getInteger(ctx, "blocks");\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).wallHeight = IntegerArgumentType.getInteger(ctx, "blocks");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.wallHeight = IntegerArgumentType.getInteger(ctx, "blocks");\n                                saveArenaConfig(arena);'),
('arena.openingWidth = Math.min(IntegerArgumentType.getInteger(ctx, "blocks"), arena.width - 1);','arena.openingWidth = Math.min(IntegerArgumentType.getInteger(ctx, "blocks"), arena.width - 1);\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).durationSeconds = IntegerArgumentType.getInteger(ctx, "seconds");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.durationSeconds = IntegerArgumentType.getInteger(ctx, "seconds");\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).spawnInterval = IntegerArgumentType.getInteger(ctx, "ticks");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.spawnInterval = IntegerArgumentType.getInteger(ctx, "ticks");\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).startSpeed = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.startSpeed = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).maxSpeed = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.maxSpeed = DoubleArgumentType.getDouble(ctx, "blocksPerSecond");\n                                saveArenaConfig(arena);'),
('get(StringArgumentType.getString(ctx, "id")).pushStrength = DoubleArgumentType.getDouble(ctx, "strength");','DashArena arena = get(StringArgumentType.getString(ctx, "id"));\n                                arena.pushStrength = DoubleArgumentType.getDouble(ctx, "strength");\n                                saveArenaConfig(arena);')
]
for old,new in patterns:
 if old not in s: raise SystemExit("Missing settings assignment: "+old)
 s=s.replace(old,new,1)
# Save custom pattern changes
s=s.replace('''                                ctx.getSource().method_9226(() -> class_2561.method_43470("Pared personalizada guardada."), false);''','''                                arena.selectedWallType = -1;
                                saveArenaConfig(arena);
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Pared personalizada guardada."), false);''')
s=s.replace('''                            get(StringArgumentType.getString(ctx, "id")).customWallPattern = null;
                            ctx.getSource()''','''                            DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                            arena.customWallPattern = null;
                            arena.selectedWallType = -1;
                            saveArenaConfig(arena);
                            ctx.getSource()''')
# delete config values when deleting
s=s.replace('''                            ARENAS.remove(id);
                            ctx.getSource()''','''                            ARENAS.remove(id);
                            removeArenaConfig(id);
                            ctx.getSource()''')
# Add selected wall commands before custom command
needle='''                .then(class_2170.method_9247("custom")'''
wallcmd='''                .then(class_2170.method_9247("spacing")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("blocks", DoubleArgumentType.doubleArg(6, 64))
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                arena.obstacleSpacing = DoubleArgumentType.getDouble(ctx, "blocks");
                                saveArenaConfig(arena);
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Separación: " + arena.obstacleSpacing + " bloques."), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("jumpspacing")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("blocks", IntegerArgumentType.integer(1, 3))
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                arena.jumpSpacing = IntegerArgumentType.getInteger(ctx, "blocks");
                                saveArenaConfig(arena);
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Separación de salto: " + arena.jumpSpacing), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("acceleration")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("enabled", IntegerArgumentType.integer(0, 1))
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                arena.accelerate = IntegerArgumentType.getInteger(ctx, "enabled") == 1;
                                saveArenaConfig(arena);
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Aceleración: " + arena.accelerate), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("walltype")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .then(class_2170.method_9244("type", IntegerArgumentType.integer(0, 30))
                            .executes(ctx -> {
                                DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                                arena.selectedWallType = IntegerArgumentType.getInteger(ctx, "type");
                                arena.customWallPattern = null;
                                saveArenaConfig(arena);
                                ctx.getSource().method_9226(() -> class_2561.method_43470("Tipo de pared fijado: " + arena.selectedWallType), false);
                                return Command.SINGLE_SUCCESS;
                            }))))
                .then(class_2170.method_9247("wallrandom")
                    .then(class_2170.method_9244("id", StringArgumentType.word())
                        .executes(ctx -> {
                            DashArena arena = get(StringArgumentType.getString(ctx, "id"));
                            arena.selectedWallType = -1;
                            arena.customWallPattern = null;
                            saveArenaConfig(arena);
                            ctx.getSource().method_9226(() -> class_2561.method_43470("Recorrido 1 activado."), false);
                            return Command.SINGLE_SUCCESS;
                        })))
'''
if needle not in s: raise SystemExit("custom command marker missing")
s=s.replace(needle,wallcmd+needle,1)
# Insert persistence helpers before tick
needle="    private static void tick(MinecraftServer server) {"
helpers='''    private static String cfg(String id, String field) { return "arena." + normalize(id) + "." + field; }

    private static void loadSavedConfig() {
        try {
            if (Files.exists(CONFIG_FILE)) try (var reader = Files.newBufferedReader(CONFIG_FILE)) { SAVED.load(reader); }
        } catch (IOException ex) { LOGGER.warn("[Fiw BlockDash] No se pudo cargar la configuración persistente", ex); }
    }

    private static void applySavedConfig(DashArena arena, class_3218 world) {
        String id = arena.id;
        arena.width = savedInt(id, "width", arena.width, 3, 64);
        arena.wallHeight = savedInt(id, "wallHeight", arena.wallHeight, 4, 8);
        arena.openingWidth = savedInt(id, "openingWidth", arena.openingWidth, 1, 6);
        arena.durationSeconds = savedInt(id, "duration", arena.durationSeconds, 10, 3600);
        arena.spawnInterval = savedInt(id, "interval", arena.spawnInterval, 10, 400);
        arena.startSpeed = savedDouble(id, "speed", arena.startSpeed, 0.1, 10.0);
        arena.maxSpeed = savedDouble(id, "maxSpeed", arena.maxSpeed, 0.1, 15.0);
        arena.pushStrength = savedDouble(id, "push", arena.pushStrength, 0.01, 3.0);
        arena.obstacleSpacing = savedDouble(id, "obstacleSpacing", 12, 6, 64);
        arena.jumpSpacing = savedInt(id, "jumpSpacing", 2, 1, 3);
        arena.accelerate = Boolean.parseBoolean(SAVED.getProperty(cfg(id, "accelerate"), "true"));
        arena.selectedWallType = savedInt(id, "wallType", arena.selectedWallType, -1, 30);
        String custom = SAVED.getProperty(cfg(id, "customWall"));
        if (custom != null) arena.setCustomWallPattern(custom);
        restorePosition(arena, world, "start");
        restorePosition(arena, world, "end");
    }

    private static void restorePosition(DashArena arena, class_3218 world, String which) {
        String x = SAVED.getProperty(cfg(arena.id, which + ".x"));
        String y = SAVED.getProperty(cfg(arena.id, which + ".y"));
        String z = SAVED.getProperty(cfg(arena.id, which + ".z"));
        if (x == null || y == null || z == null) return;
        try {
            class_243 pos = new class_243(Double.parseDouble(x), Double.parseDouble(y), Double.parseDouble(z));
            if (which.equals("start")) arena.restoreStart(world, pos); else arena.restoreEnd(world, pos);
        } catch (NumberFormatException ex) { LOGGER.warn("[Fiw BlockDash] Coordenadas guardadas inválidas para " + arena.id); }
    }

    private static int savedInt(String id, String key, int fallback, int min, int max) {
        try { int value = Integer.parseInt(SAVED.getProperty(cfg(id, key), Integer.toString(fallback))); return Math.max(min, Math.min(max, value)); }
        catch (NumberFormatException ex) { return fallback; }
    }
    private static double savedDouble(String id, String key, double fallback, double min, double max) {
        try { double value = Double.parseDouble(SAVED.getProperty(cfg(id, key), Double.toString(fallback))); return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback; }
        catch (NumberFormatException ex) { return fallback; }
    }

    private static void saveArenaConfig(DashArena arena) {
        String id = arena.id;
        SAVED.setProperty(cfg(id, "width"), Integer.toString(arena.width));
        SAVED.setProperty(cfg(id, "wallHeight"), Integer.toString(arena.wallHeight));
        SAVED.setProperty(cfg(id, "openingWidth"), Integer.toString(arena.openingWidth));
        SAVED.setProperty(cfg(id, "duration"), Integer.toString(arena.durationSeconds));
        SAVED.setProperty(cfg(id, "interval"), Integer.toString(arena.spawnInterval));
        SAVED.setProperty(cfg(id, "speed"), Double.toString(arena.startSpeed));
        SAVED.setProperty(cfg(id, "maxSpeed"), Double.toString(arena.maxSpeed));
        SAVED.setProperty(cfg(id, "push"), Double.toString(arena.pushStrength));
        SAVED.setProperty(cfg(id, "obstacleSpacing"), Double.toString(arena.obstacleSpacing));
        SAVED.setProperty(cfg(id, "jumpSpacing"), Integer.toString(arena.jumpSpacing));
        SAVED.setProperty(cfg(id, "accelerate"), Boolean.toString(arena.accelerate));
        SAVED.setProperty(cfg(id, "wallType"), Integer.toString(arena.selectedWallType));
        if (arena.customWallPattern == null) SAVED.remove(cfg(id, "customWall")); else SAVED.setProperty(cfg(id, "customWall"), arena.customWallPattern);
        savePosition(arena, "start", arena.getStartPosition());
        savePosition(arena, "end", arena.getEndPosition());
        writeSavedConfig();
    }

    private static void savePosition(DashArena arena, String which, class_243 pos) {
        String[] axes = {"x", "y", "z"};
        if (pos == null) { for (String axis : axes) SAVED.remove(cfg(arena.id, which + "." + axis)); return; }
        SAVED.setProperty(cfg(arena.id, which + ".x"), Double.toString(pos.field_1352));
        SAVED.setProperty(cfg(arena.id, which + ".y"), Double.toString(pos.field_1351));
        SAVED.setProperty(cfg(arena.id, which + ".z"), Double.toString(pos.field_1350));
    }

    private static void removeArenaConfig(String id) {
        String prefix = "arena." + normalize(id) + ".";
        for (String key : SAVED.stringPropertyNames()) if (key.startsWith(prefix)) SAVED.remove(key);
        writeSavedConfig();
    }

    private static void writeSavedConfig() {
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (var writer = Files.newBufferedWriter(CONFIG_FILE)) { SAVED.store(writer, "Fiw BlockDash saved arena settings"); }
        } catch (IOException ex) { LOGGER.warn("[Fiw BlockDash] No se pudo guardar la configuración persistente", ex); }
    }

'''
if needle not in s: raise SystemExit("tick insertion marker missing")
s=s.replace(needle,helpers+needle,1)
p.write_text(s)
# Add field + wall selection in arena
p=arenas[0]; a=p.read_text()
accessors = """    class_243 getStartPosition() { return start; }
    class_243 getEndPosition() { return end; }
    void restoreStart(class_3218 world, class_243 pos) { setStart(world, pos); }
    void restoreEnd(class_3218 world, class_243 pos) { setEnd(world, pos); }

"""
if "getStartPosition()" not in a:
    marker = "    void setStart(class_3218 world, class_243 pos) {"
    if marker not in a: raise SystemExit("arena start setter marker missing")
    a = a.replace(marker, accessors + marker, 1)

if "int selectedWallType = -1;" not in a:
 a=a.replace("    String customWallPattern;","    String customWallPattern;\n    int selectedWallType = -1;")
a=a.replace("int pattern = random.method_43048(20);","int pattern = selectedWallType >= 0 ? selectedWallType : Math.floorMod(designIndex++, DESIGNS.length);")
p.write_text(a)
print("Added persistent arena settings and selectable wall types.")
