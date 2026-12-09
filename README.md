# Fiw BlockDash 3.3.0 — reconstrucción

Fabric Minecraft 1.21.1, Java 21 y Fabric API. Compatible con servidor dedicado y servidor integrado. Con mixin de colisión de movimiento, sin dependencia de Cobblemon. Esta rama conserva intacto el historial anterior en main.

## Uso
1. Instala el JAR remapeado y retira el JAR viejo de BlockDash (no otros mods). Haz copia del mundo antes de probar.
2. En la plataforma, con permisos OP (o trucos en individual): /blockdash create main. Si existe el fichero config/fiw-blockdash.properties anterior, intenta importar los ajustes de la arena con el mismo nombre.
3. En el centro del extremo de aparición de paredes: /blockdash setstart main. En el centro del otro extremo: /blockdash setend main. Misma altura y mismo eje X o Z, longitud 16–128.
4. /blockdash width main 9; /blockdash opening main 3; /blockdash duration main 120; /blockdash speed main 2.8; /blockdash maxspeed main 5.5; /blockdash push main 0.9
5. /blockdash route main 1 (1–3); /blockdash start main
6. /blockdash stop main; /blockdash info main

Las paredes son displays con volúmenes sólidos integrados en la resolución de movimiento de Minecraft (cliente y servidor). El servidor resuelve penetraciones y envía el impulso explícitamente; el contacto repetido no permite atravesar la pared. Instalar la misma versión en cliente y servidor. No sustituyen ni destruyen los bloques de la pista. Los saltos obligatorios son de un bloque. Los diseños y colores siguen secuencias fijas; hay separación mínima según ancho y velocidad. El parkour intercalado usa plataformas sólidas temporales estáticas de hormigón amarillo, no plataformas móviles. Se activa cada 8 paredes cuando se hayan retirado las anteriores, en arenas de 24+ bloques y ancho 7+. Puede desactivarse con /blockdash parkour main 0. No se toca el suelo original; únicamente se ocupa aire si hay sitio y se limpian las plataformas al terminar. Hay recuperación de bloques temporales en arranque. No hay GUI en esta reconstrucción; se conservan comandos de configuración y diseño personalizado seguro. Los parámetros antiguos que excedan los límites nuevos se acotan.

Más comandos: height, gap, interval, spacing, acceleration, jumpspacing, walltype (0–15), wallrandom (reactiva recorrido fijo), custom (filas de 0/1 separadas por / y del ancho de arena), customclear, delete, list.

El nuevo fichero de configuración está en el mundo: fiw-blockdash-v3.properties.
El workflow prueba la geometría y compila el JAR; no sustituye una prueba real de juego.

`/blockdash selftest`: prueba de colisión nativa, salto y hueco libre con una entidad temporal en aire. La prueba automática de arranque no sustituye una sesión multijugador.

3.3.0: walltypes 12–14 are moving solid parkour groups with no knockback; 15 is a jump-through opening. Landing, walking and takeoff use native collision; top contacts are not classified as lateral hits. No static parkour pauses in normal routes. `/blockdash parkour main 0` replaces mobile parkour with a low hurdle. `/blockdash walltype main 12` isolates mobile parkour; `/blockdash walltype main 6` isolates jump bars; `/blockdash wallrandom main` restores the route.

Client-side support carry follows the last supporting display's actual horizontal translation, once per tick, with no velocity boost and no second server-side carry. It is released immediately on jump. Requires client and server on the same version; real multiplayer latency and rider feel still require a human playtest.

3.3.0: removed the client carry mixin and horizontal correction for parkour platforms; no automatic horizontal movement when standing on a platform. Native collision still supports landing. Broader 3-deep, 3–5-wide platforms, timed double hurdle (16), raised doorway with solid non-pushing sill (15). Four fixed routes. `/blockdash testcourse main` loads a 150-second progressive test profile (3.0–4.5 b/s, parkour enabled) while preserving positions, width, height and push. `/blockdash start main` starts it. Test server exercises native collision and a translated platform without lateral displacement. Actual gameplay with a connected client remains to be tested.

3.4.0: Obstacles enter row by row from start, instead of appearing with their leading row several blocks into the arena. All cells travel at the same speed. Parkour is compact with 2x2–3x2 landings, one-block default gaps, and staggered lanes; no carry or horizontal correction for parkour. Revised route 4 with jump windows earlier and reduced blank time, test preset 3.4–5.0 b/s, 150 s, spacing 7 subject to safe traversal minimum. Normal wall push preserved. Verify in real gameplay; no client playtest has been run.

## 3.5.0 — Recorrido 1 personalizado
25 user-approved obstacles (19 walls, 6 parkours), 10-wide, #10 reversed, deterministic repeating laps until duration expires. Five stages per lap, default 3/3.3/3.7/4/4.5 b/s; each obstacle keeps its speed through its lifetime. Catch-up protection at stage transitions. `/blockdash testcourse main` selects course and sets width, height, speed and spacing defaults without changing duration, positions or push. `/blockdash duration main 60` or `600`, `/blockdash parkourspacing main 12`, `/blockdash start main`. Other routes and individual test designs retained. Win on timer if still inside. Actual client gameplay still needs testing.

3.5.1: difficulty increases only in the first lap. Obstacle 21 and every obstacle thereafter retain configured maximum speed, including every later lap. With acceleration disabled, all waves travel at configured initial speed. Lap counter and obstacle numbering still repeat independently of difficulty.

3.5.2: Course 1 windows #5, #19, #23 gain one roof-height block, keeping the horizontal holes and one-block sill. Full parkour waves now recover actual side overlap against merged platform intervals without knockback; descending top landings recover vertical penetration, and standing on top has no horizontal carry. Standard wall impulse logic unchanged. Added geometry and actual movement-resolver tests. Real client playtesting remains required.

3.5.3: non-impulse sills in jump openings, independent mixed-wave collision, bounded jump lip/landing recovery, relative position packets preserve jump momentum. `/blockdash practice main 10` repeats parkour #10; `practice main 5` repeats raised window #5; `practice main 0` restores the full course. Geometry, timing, level caps and ordinary wall impulses retained. Client playtest still required.
