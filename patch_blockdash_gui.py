from pathlib import Path
import json
root = Path(".")
d = root / "src/main/java/com/fiw/blockdash"
d.mkdir(parents=True, exist_ok=True)
(d / "BlockDashScreen.java").write_text(r'''package com.fiw.blockdash;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
public final class BlockDashScreen extends class_437 {
 private String arena="main", status="Escribe el nombre de la arena.";
 private class_342 arenaField;
 private int top;
 public BlockDashScreen(){super(class_2561.method_43470("Fiw BlockDash"));}
 String arenaId(){return arena;}
 @Override public boolean method_25421(){return false;}
 @Override public void method_25420(class_332 ctx,int mx,int my,float delta){}
 @Override protected void method_25426(){
  int cx=field_22789/2;
  int h=Math.max(14,Math.min(20,(field_22790-64)/6-3)), step=h+3;
  top=Math.max(4,(field_22790-(6*step+56))/2);
  int y=top+32;
  arenaField=new class_342(field_22793,cx-105,y,102,h,class_2561.method_43470("Nombre de arena"));
  arenaField.method_1852(arena);
  arenaField.method_1890(v->v.matches("[a-zA-Z0-9_-]{0,32}"));
  arenaField.method_1863(v->arena=v);
  method_37063(arenaField);
  add("Crear / cargar",cx+3,y,102,h,()->send("create"));y+=step;
  add("Guardar INICIO",cx-105,y,102,h,()->send("setstart"));
  add("Guardar FINAL",cx+3,y,102,h,()->send("setend"));y+=step;
  add("INICIAR",cx-105,y,102,h,()->send("start"));
  add("DETENER",cx+3,y,102,h,()->send("stop"));y+=step;
  add("Velocidad y tiempo",cx-105,y,102,h,()->openSettings(false));
  add("Paredes y espacio",cx+3,y,102,h,()->openSettings(true));y+=step;
  add("Editor de paredes",cx-105,y,102,h,()->{if(validArena())class_310.method_1551().method_1507(new BlockDashWallEditor(this));});
  add("Información",cx+3,y,102,h,()->send("info"));y+=step;
  add("Cerrar",cx-105,y,210,h,this::method_25419);
 }
 private boolean validArena(){if(arena.matches("[a-zA-Z0-9_-]{1,32}"))return true;status="Escribe un nombre de arena válido.";return false;}
 private void openSettings(boolean geometry){if(validArena())class_310.method_1551().method_1507(new BlockDashAdvancedScreen(this,geometry));}
 private void add(String s,int x,int y,int w,int h,Runnable action){method_37063(class_4185.method_46430(class_2561.method_43470(s),b->action.run()).method_46434(x,y,w,h).method_46431());}
 private void send(String action){
  if(!validArena())return;
  class_310 c=class_310.method_1551();
  if(c.method_1562()==null){status="No hay conexión con el servidor.";return;}
  c.method_1562().method_45730("blockdash "+action+" "+arena);
  status="Enviado: "+action+". Revisa el chat.";
 }
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  int cx=field_22789/2;
  ctx.method_25294(0,0,field_22789,field_22790,0x99000000);
  ctx.method_25294(cx-118,top,cx+118,field_22790-top,0xF0101020);
  super.method_25394(ctx,mx,my,delta);
  ctx.method_27534(field_22793,class_2561.method_43470("FIW BLOCKDASH"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470("Arena · Configuración y partidas"),cx,top+19,0xFFFFFFFF);
  ctx.method_27534(field_22793,class_2561.method_43470(status),cx,field_22790-top-13,0xFFBBBBBB);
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
 private final BlockDashScreen parent;
 private final boolean[][] cells;
 private String status="Pulsa cada casilla: sólido / hueco";
 @Override public boolean method_25421(){return false;}
 @Override public void method_25420(class_332 ctx,int mx,int my,float delta){}
 public BlockDashWallEditor(BlockDashScreen parent){this(parent,initial());}
 private BlockDashWallEditor(BlockDashScreen parent,boolean[][] cells){super(class_2561.method_43470("Editor de paredes"));this.parent=parent;this.cells=cells;}
 private static boolean[][] initial(){boolean[][] a=new boolean[5][9];for(int r=0;r<5;r++)for(int c=0;c<9;c++)a[r][c]=!(c>=3&&c<=5);return a;}
 @Override protected void method_25426(){
  int sx=field_22789/2-81,sy=Math.max(28,field_22790/2-76);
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
  add("Recorrido 1",field_22789/2+4,y,100,20,()->{send("blockdash customclear "+parent.arenaId());class_310.method_1551().method_1507(parent);});
  add("Volver",field_22789/2-104,y+24,208,20,()->class_310.method_1551().method_1507(parent));
 }
 private boolean[][] copy(){boolean[][] a=new boolean[5][9];for(int r=0;r<5;r++)System.arraycopy(cells[r],0,a[r],0,9);return a;}
 private void save(){StringBuilder s=new StringBuilder();for(int r=0;r<5;r++){if(r>0)s.append('/');for(int c=0;c<9;c++)s.append(cells[r][c]?'1':'0');}boolean hasBlock=false;for(boolean[] row:cells)for(boolean cell:row)hasBlock|=cell;if(!hasBlock){status="Añade algún bloque.";return;}send("blockdash custom "+parent.arenaId()+" "+s);status="Diseño enviado. Revisa el chat.";}
 private void add(String label,int x,int y,int w,int h,Runnable action){method_37063(class_4185.method_46430(class_2561.method_43470(label),b->action.run()).method_46434(x,y,w,h).method_46431());}
 private static void send(String command){class_310 c=class_310.method_1551();if(c.method_1562()!=null)c.method_1562().method_45730(command);}
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  ctx.method_25294(0,0,field_22789,field_22790,0x99000000);int cx=field_22789/2,top=Math.max(8,field_22790/2-92);
  ctx.method_25294(cx-118,top,cx+118,Math.min(field_22790-5,top+166),0xD9101020);
  super.method_25394(ctx,mx,my,delta);
  ctx.method_27534(field_22793,class_2561.method_43470("EDITOR DE PAREDES"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470(status),cx,top+21,0xFFFFFFFF);

 }
}
''')
(d / "BlockDashAdvancedScreen.java").write_text(r'''package com.fiw.blockdash;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
public final class BlockDashAdvancedScreen extends class_437 {
 private final BlockDashScreen parent;
 private final boolean geometry;
 private final String[] labels, commands;
 private final double[] mins,maxs;
 private final boolean[] integers;
 private final String[] values=new String[5];
 private String status="Introduce un valor y pulsa Aplicar.";
 private int top,rowHeight,step;
 public BlockDashAdvancedScreen(BlockDashScreen parent,boolean geometry){
  super(class_2561.method_43470("Ajustes BlockDash"));
  this.parent=parent;this.geometry=geometry;
  if(geometry){
   labels=new String[]{"Separación (b)","Salto-pared (b)","Aceleración 0/1","Tipo (0-30)"};
   commands=new String[]{"spacing","jumpspacing","acceleration","walltype"};
   mins=new double[]{6,1,0,0};maxs=new double[]{64,3,1,30};
   integers=new boolean[]{true,true,true,true};
  }else{
   labels=new String[]{"Velocidad inicial","Velocidad máxima","Duración (s)","Separación (b)","Empuje"};
   commands=new String[]{"speed","maxspeed","duration","spacing","push"};
   mins=new double[]{0.1,0.1,10,6,0.01};maxs=new double[]{10,15,3600,64,3};
   integers=new boolean[]{false,false,true,true,false};
  }
  java.util.Arrays.fill(values,"");
 }
 @Override public boolean method_25421(){return false;}
 @Override public void method_25420(class_332 ctx,int mx,int my,float delta){}
 @Override protected void method_25426(){
  int cx=field_22789/2;
  rowHeight=Math.max(14,Math.min(20,(field_22790-64)/6-3));step=rowHeight+3;
  top=Math.max(4,(field_22790-(6*step+56))/2);
  int y=top+32;
  for(int i=0;i<labels.length;i++){
   final int k=i;
   class_342 field=new class_342(field_22793,cx+4,y,57,rowHeight,class_2561.method_43470(labels[i]));
   field.method_1852(values[i]);
   field.method_1890(v->v.matches("[0-9.,]{0,12}"));
   field.method_1863(v->values[k]=v);
   method_37063(field);
   add("Aplicar",cx+64,y,49,rowHeight,()->apply(k));y+=step;
  }
  if(geometry){add("Activar Recorrido 1",cx-113,y,226,rowHeight,()->send("wallrandom",""));y+=step;}
  add("Volver",cx-113,y,226,rowHeight,()->class_310.method_1551().method_1507(parent));
 }
 private void apply(int i){
  try{
   double n=Double.parseDouble(values[i].replace(',','.'));
   if(!Double.isFinite(n)||n<mins[i]||n>maxs[i]||(integers[i]&&n!=Math.rint(n)))throw new NumberFormatException();
   send(commands[i],integers[i]?Integer.toString((int)n):Double.toString(n));
  }catch(NumberFormatException ex){status="Valor válido: "+mins[i]+" - "+maxs[i];}
 }
 private void send(String command,String value){
  class_310 c=class_310.method_1551();
  if(c.method_1562()==null){status="Sin conexión con el servidor.";return;}
  c.method_1562().method_45730("blockdash "+command+" "+parent.arenaId()+(value.isEmpty()?"":" "+value));
  status="Enviado. Consulta el chat para confirmar.";
 }
 private void add(String label,int x,int y,int w,int h,Runnable action){method_37063(class_4185.method_46430(class_2561.method_43470(label),b->action.run()).method_46434(x,y,w,h).method_46431());}
 @Override public void method_25394(class_332 ctx,int mx,int my,float delta){
  int cx=field_22789/2;
  ctx.method_25294(0,0,field_22789,field_22790,0x99000000);
  ctx.method_25294(cx-125,top,cx+125,field_22790-top,0xF0101020);
  super.method_25394(ctx,mx,my,delta);
  ctx.method_27534(field_22793,class_2561.method_43470(geometry?"PAREDES Y ESPACIO":"VELOCIDAD Y TIEMPO"),cx,top+7,0xFFB35CFF);
  ctx.method_27534(field_22793,class_2561.method_43470("Arena: "+parent.arenaId()),cx,top+19,0xFFFFFFFF);
  for(int i=0;i<labels.length;i++)ctx.method_27534(field_22793,class_2561.method_43470(labels[i]),cx-56,top+32+i*step+(rowHeight-8)/2,0xFFFFFFFF);
  ctx.method_27534(field_22793,class_2561.method_43470(status),cx,field_22790-top-13,0xFFBBBBBB);
 }
}
''')
mf=list(root.rglob("fabric.mod.json"))
if len(mf)!=1: raise SystemExit(f"fabric.mod.json count {len(mf)}")
raw=mf[0].read_text().replace(chr(92)+"n","").strip();m=json.loads(raw);m["environment"]="*";m["version"]="0.2.3";m.setdefault("entrypoints",{})["client"]=["com.fiw.blockdash.FiwBlockDashClient"]
mf[0].write_text(json.dumps(m,indent=2)+"\n")
print("Generated client screen and /blockdashui.")
