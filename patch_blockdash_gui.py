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
 private double speed=2.0,push=0.16; private int duration=90,widthValue=9;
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
  add("Información",cx-105,y,210,20,"blockdash info "+A);y+=24;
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
  ctx.method_27534(field_22793,class_2561.method_43470("Abre con /blockdashui"),cx,top+278,0xFFBBBBBB);
  super.method_25394(ctx,mx,my,delta);
 }
}
''')
(d / "FiwBlockDashClient.java").write_text(r'''package com.fiw.blockdash;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.class_310;
public final class FiwBlockDashClient implements ClientModInitializer {
 @Override public void onInitializeClient(){
  ClientCommandRegistrationCallback.EVENT.register((dispatcher,registryAccess)->
   dispatcher.register(ClientCommandManager.literal("blockdashui").executes(context->{
    class_310.method_1551().method_1507(new BlockDashScreen());return 1;
   })));
 }
}
''')
mf=list(root.rglob("fabric.mod.json"))
if len(mf)!=1: raise SystemExit(f"fabric.mod.json count {len(mf)}")
raw=mf[0].read_text().replace(chr(92)+"n","").strip();m=json.loads(raw);m["environment"]="*";m.setdefault("entrypoints",{})["client"]=["com.fiw.blockdash.FiwBlockDashClient"]
mf[0].write_text(json.dumps(m,indent=2)+"\n")
print("Generated client screen and /blockdashui.")
