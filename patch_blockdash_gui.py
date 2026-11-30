from pathlib import Path
import json
root = Path(".")
d = root / "src/main/java/com/fiw/blockdash"
d.mkdir(parents=True, exist_ok=True)
(d / "BlockDashScreen.java").write_text(r'''package com.fiw.blockdash;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4185;
import net.minecraft.class_437;
public final class BlockDashScreen extends class_437 {
 private static final String A="main";
 private double speed=2.0,push=0.16; private int duration=90,widthValue=9,wallType=0;
 public BlockDashScreen(){super(class_2561.method_43470("Fiw BlockDash"));}
 @Override protected void method_25426(){
  int cx=field_22789/2,y=Math.max(32,field_22790/2-110);
  add("Crear arena «main»",cx-105,y,210,20,"blockdash create "+A);y+=24;
  add("Guardar INICIO",cx-105,y,102,20,"blockdash setstart "+A);
  add("Guardar FINAL",cx+3,y,102,20,"blockdash setend "+A);y+=24;
  add("Velocidad −",cx-105,y,102,20,()->{speed=Math.max(.1,speed-.5);send("blockdash speed "+A+" "+speed);});
  add("Velocidad +",cx+3,y,102,20,()->{speed=Math.min(10,speed+.5);send("blockdash speed "+A+" "+speed);});y+=24;
  add("Duración −10s",cx-105,y,102,20,()->{duration=Math.max(10,duration-10);send("blockdash duration "+A+" "+duration);});
  add("Duración +10s",cx+3,y,102,20,()->{duration=Math.min(3600,duration+10);send("blockdash duration "+A+" "+duration);});y+=24;
  add("Empuje −",cx-105,y,102,20,()->{push=Math.max(.01,Math.round((push-.04)*100)/100.0);send("blockdash push "+A+" "+push);});
  add("Empuje +",cx+3,y,102,20,()->{push=Math.min(3,Math.round((push+.04)*100)/100.0);send("blockdash push "+A+" "+push);});y+=24;
  add("Anchura −",cx-105,y,102,20,()->{widthValue=Math.max(3,widthValue-1);send("blockdash width "+A+" "+widthValue);});
  add("Anchura +",cx+3,y,102,20,()->{widthValue=Math.min(64,widthValue+1);send("blockdash width "+A+" "+widthValue);});y+=24;
  add("INICIAR",cx-105,y,102,20,"blockdash start "+A);
  add("DETENER",cx+3,y,102,20,"blockdash stop "+A);y+=24;
  add("Editor de paredes",cx-105,y,210,20,()->class_310.method_1551().method_1507(new BlockDashWallEditor(this)));y+=24;
  add("Tipo pared −",cx-105,y,102,20,()->{wallType=Math.max(0,wallType-1);send("blockdash walltype "+A+" "+wallType);});
  add("Tipo pared +",cx+3,y,102,20,()->{wallType=Math.min(19,wallType+1);send("blockdash walltype "+A+" "+wallType);});y+=24;
  add("Paredes aleatorias",cx-105,y,210,20,"blockdash wallrandom "+A);y+=24;
  add("Más ajustes",cx-105,y,210,20,()->class_310.method_1551().method_1507(new BlockDashAdvancedScreen(this)));y+=24;
  add("Cerrar",cx-105,y,210,20,this::method_25419);
 }
 private void add(String s,int x,int y,int w,int h,String command){add(s,x,y,w,h,()->send(command));}
 private void add(String s,int x,int y,int w,int h,Runnable action){
  method_37063(class_4185.method_46430(class_2561.method_43470(s),b->action.run()).method_46434(x,y,w,h).method_46431());
 }
 private static void send(String command){class_310 c=class_310.method_1551();if(c.method_1562()!=null)c.method_1562().method_45730(command);}
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  method_25420(ctx,mx,my,delta);int cx=field_22789/2,top=Math.max(8,field_22790/2-136);
  ctx.method_25294(cx-125,top,cx+125,Math.min(field_22790-5,top+292),0xD9101020);
  ctx.method_27534(field_22793,class_2561.method_43470("FIW BLOCKDASH"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470("Arena: main | Panel de configuración"),cx,top+21,0xFFFFFFFF);
  super.method_25394(ctx,mx,my,delta);
 }
}
''')
(d / "FiwBlockDashClient.java").write_text(r'''package com.fiw.blockdash;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.class_310;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.class_304;
public final class FiwBlockDashClient implements ClientModInitializer {
 private boolean pending;
 @Override public void onInitializeClient(){
  class_304 key=KeyBindingHelper.registerKeyBinding(new class_304("key.fiw_blockdash.menu", 299, "category.fiw_blockdash"));
  ClientTickEvents.END_CLIENT_TICK.register(client->{
   while(key.method_1436()) pending=true;
   if(pending && client.field_1755==null && client.field_1724!=null){
    pending=false;
    System.out.println("[Fiw BlockDash] Abriendo pantalla en tick cliente");
    client.method_1507(new BlockDashScreen());
   }
  });
  System.out.println("[Fiw BlockDash] CLIENT initializer ejecutado");
  ClientCommandRegistrationCallback.EVENT.register((dispatcher,registryAccess)->{
   System.out.println("[Fiw BlockDash] Registrando comandos cliente /blockdashui y /blockdashmenu");
   dispatcher.register(ClientCommandManager.literal("blockdashui").executes(context->{
    pending=true;return 1;
   }));
   dispatcher.register(ClientCommandManager.literal("blockdashmenu").executes(context->{
    pending=true;return 1;
   }));
  });
 }
}
''')
(d / "BlockDashWallEditor.java").write_text(r'''package com.fiw.blockdash;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4185;
import net.minecraft.class_437;
public final class BlockDashWallEditor extends class_437 {
 private final class_437 parent;
 private final boolean[][] cells;
 public BlockDashWallEditor(class_437 parent){this(parent,initial());}
 private BlockDashWallEditor(class_437 parent,boolean[][] cells){super(class_2561.method_43470("Editor de paredes"));this.parent=parent;this.cells=cells;}
 private static boolean[][] initial(){boolean[][] a=new boolean[5][9];for(int r=0;r<5;r++)for(int c=0;c<9;c++)a[r][c]=!(c>=3&&c<=5);return a;}
 @Override protected void method_25426(){
  int sx=field_22789/2-81,sy=Math.max(36,field_22790/2-58);
  for(int r=0;r<5;r++)for(int c=0;c<9;c++){
   final int rr=r,cc=c;
   String label=cells[r][c]?"■":"·";
   method_37063(class_4185.method_46430(class_2561.method_43470(label),b->{
    boolean[][] copy=copy();copy[rr][cc]=!copy[rr][cc];
    class_310.method_1551().method_1507(new BlockDashWallEditor(parent,copy));
   }).method_46434(sx+c*18,sy+r*18,16,16).method_46431());
  }
  int y=sy+104;
  add("Guardar diseño",field_22789/2-104,y,100,20,this::save);
  add("Aleatorias",field_22789/2+4,y,100,20,()->{send("blockdash customclear main");class_310.method_1551().method_1507(parent);});
  add("Volver",field_22789/2-104,y+24,208,20,()->class_310.method_1551().method_1507(parent));
 }
 private boolean[][] copy(){boolean[][] a=new boolean[5][9];for(int r=0;r<5;r++)System.arraycopy(cells[r],0,a[r],0,9);return a;}
 private void save(){StringBuilder s=new StringBuilder();for(int r=0;r<5;r++){if(r>0)s.append('/');for(int c=0;c<9;c++)s.append(cells[r][c]?'1':'0');}send("blockdash custom main "+s);class_310.method_1551().method_1507(parent);}
 private void add(String label,int x,int y,int w,int h,Runnable action){method_37063(class_4185.method_46430(class_2561.method_43470(label),b->action.run()).method_46434(x,y,w,h).method_46431());}
 private static void send(String command){class_310 c=class_310.method_1551();if(c.method_1562()!=null)c.method_1562().method_45730(command);}
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  method_25420(ctx,mx,my,delta);int cx=field_22789/2,top=Math.max(8,field_22790/2-92);
  ctx.method_25294(cx-118,top,cx+118,Math.min(field_22790-5,top+166),0xD9101020);
  ctx.method_27534(field_22793,class_2561.method_43470("EDITOR DE PAREDES"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470("Pulsa cada casilla: ■ sólido  · hueco"),cx,top+21,0xFFFFFFFF);
  ctx.method_27534(field_22793,class_2561.method_43470("9 columnas · 5 filas · concreto de un color"),cx,top+126,0xFFBBBBBB);
  super.method_25394(ctx,mx,my,delta);
 }
}
''')
(d / "BlockDashAdvancedScreen.java").write_text(r'''package com.fiw.blockdash;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4185;
import net.minecraft.class_437;
public final class BlockDashAdvancedScreen extends class_437 {
 private final class_437 parent;
 private double maxSpeed=5.0;
 private int interval=80,wallHeight=5,gap=3;
 public BlockDashAdvancedScreen(class_437 parent){super(class_2561.method_43470("Ajustes avanzados"));this.parent=parent;}
 @Override protected void method_25426(){
  int cx=field_22789/2,y=Math.max(24,field_22790/2-82);
  add("Velocidad máxima −",cx-105,y,102,20,()->{maxSpeed=Math.max(.1,maxSpeed-.5);send("blockdash maxspeed main "+maxSpeed);});
  add("Velocidad máxima +",cx+3,y,102,20,()->{maxSpeed=Math.min(15,maxSpeed+.5);send("blockdash maxspeed main "+maxSpeed);});y+=24;
  add("Intervalo −10",cx-105,y,102,20,()->{interval=Math.max(10,interval-10);send("blockdash interval main "+interval);});
  add("Intervalo +10",cx+3,y,102,20,()->{interval=Math.min(400,interval+10);send("blockdash interval main "+interval);});y+=24;
  add("Altura −",cx-105,y,102,20,()->{wallHeight=Math.max(4,wallHeight-1);send("blockdash wallheight main "+wallHeight);});
  add("Altura +",cx+3,y,102,20,()->{wallHeight=Math.min(8,wallHeight+1);send("blockdash wallheight main "+wallHeight);});y+=24;
  add("Hueco −",cx-105,y,102,20,()->{gap=Math.max(1,gap-1);send("blockdash gap main "+gap);});
  add("Hueco +",cx+3,y,102,20,()->{gap=Math.min(6,gap+1);send("blockdash gap main "+gap);});y+=24;
  add("Información",cx-105,y,210,20,"blockdash info main");y+=24;
  add("Volver",cx-105,y,210,20,()->class_310.method_1551().method_1507(parent));
 }
 private void add(String label,int x,int y,int w,int h,String command){add(label,x,y,w,h,()->send(command));}
 private void add(String label,int x,int y,int w,int h,Runnable action){method_37063(class_4185.method_46430(class_2561.method_43470(label),b->action.run()).method_46434(x,y,w,h).method_46431());}
 private static void send(String command){class_310 c=class_310.method_1551();if(c.method_1562()!=null)c.method_1562().method_45730(command);}
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  method_25420(ctx,mx,my,delta);int cx=field_22789/2,top=Math.max(8,field_22790/2-104);
  ctx.method_25294(cx-118,top,cx+118,Math.min(field_22790-5,top+192),0xD9101020);
  ctx.method_27534(field_22793,class_2561.method_43470("AJUSTES AVANZADOS"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470("Velocidad, frecuencia y geometría"),cx,top+21,0xFFFFFFFF);
  super.method_25394(ctx,mx,my,delta);
 }
}
''')
mf=list(root.rglob("fabric.mod.json"))
if len(mf)!=1: raise SystemExit(f"fabric.mod.json count {len(mf)}")
raw=mf[0].read_text().replace(chr(92)+"n","").strip();m=json.loads(raw);m["environment"]="*";m.setdefault("entrypoints",{})["client"]=["com.fiw.blockdash.FiwBlockDashClient"]
mf[0].write_text(json.dumps(m,indent=2)+"\n")
print("Generated client screen and /blockdashui.")
