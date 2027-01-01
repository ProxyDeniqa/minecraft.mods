package probe;
import net.minecraft.client.*;import net.neoforged.bus.api.*;import net.neoforged.fml.common.Mod;import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.*;import java.nio.file.*;import java.util.*;
/** script lines: "<tick> /cmd" | "<tick> shot name" | "<tick> hud 0|1" | "<tick> f5 n" | "<tick> down|up key.name" | "<tick> fps name" | "<tick> quit" (ticks since in world) */
@Mod(value="probe",dist=net.neoforged.api.distmarker.Dist.CLIENT)
public class Probe{
net.minecraft.client.gui.screens.Screen last; List<String[]> s=new ArrayList<>();int t=0;String shot;long f0;int frames;
 public Probe(){try{for(String l:Files.readAllLines(Path.of(System.getProperty("probe")))){l=l.trim();if(l.isEmpty()||l.startsWith("#"))continue;s.add(l.split(" ",2));}}catch(Exception e){throw new RuntimeException(e);}
  s.sort(Comparator.comparingInt(a->Integer.parseInt(a[0])));NeoForge.EVENT_BUS.addListener(this::tick);NeoForge.EVENT_BUS.addListener(this::frame);}
 void tick(ClientTickEvent.Post e){Minecraft m=Minecraft.getInstance();if(m.level==null&&m.screen!=null&&m.screen!=last){last=m.screen;System.out.println("[probe] screen "+last.getClass().getSimpleName()+" "+last.getTitle().getString());}if(m.level==null&&(m.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen||m.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen)){for(var c:new ArrayList<>(m.screen.children()))if(c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().matches(".*(know what|Proceed|Yes).*")){System.out.println("[probe] press "+b.getMessage().getString());b.onPress();break;}}if(m.level==null||m.player==null||m.getOverlay()!=null)return;
  if(m.screen instanceof net.minecraft.client.gui.screens.PauseScreen||m.screen instanceof net.minecraft.client.gui.screens.DeathScreen)m.setScreen(null);
  t++;while(!s.isEmpty()&&Integer.parseInt(s.get(0)[0])<=t){String c=s.remove(0)[1];System.out.println("[probe] "+t+" "+c);try{run(m,c);}catch(Throwable x){x.printStackTrace();}}}
 void run(Minecraft m,String c){String[] a=c.split(" ");
  if(c.startsWith("/")){var sv=m.getSingleplayerServer();String q=c.substring(1);if(sv!=null)sv.execute(()->{var p=sv.getPlayerList().getPlayers().get(0);sv.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4),q);});else m.player.connection.sendCommand(q);}
  else switch(a[0]){case "shot"->shot=a[1];case "hud"->m.options.hideGui=a[1].equals("0");case "f5"->m.options.setCameraType(CameraType.values()[Integer.parseInt(a[1])]);
   case "down","up"->{for(KeyMapping k:m.options.keyMappings)if(k.getName().equals(a[1])){k.setDown(a[0].equals("down"));if(a[0].equals("down"))KeyMapping.click(k.getKey());}}
   case "dev"->{var sv=m.getSingleplayerServer();String[] b=Arrays.copyOfRange(a,1,a.length);sv.execute(()->{try{Class.forName("com.proxydeniqa.mechforge.DevKit").getMethod("run",net.minecraft.server.level.ServerPlayer.class,String[].class).invoke(null,sv.getPlayerList().getPlayers().get(0),b);}catch(Throwable x){x.printStackTrace();}});}
   case "look"->{m.player.setYRot(Float.parseFloat(a[1]));m.player.setXRot(Float.parseFloat(a[2]));}
   case "veil"->{try{Class.forName("com.proxydeniqa.deepwell.client.AirHost").getField("veil").setFloat(null,Float.parseFloat(a[1]));}catch(Exception x){x.printStackTrace();}}
   case "light"->{try{Class.forName("com.proxydeniqa.mechforge.client.fx.Chips").getField("light").setBoolean(null,a[1].equals("1"));}catch(Exception x){x.printStackTrace();}}
   case "sounds"->{try{var f=net.minecraft.client.sounds.SoundManager.class.getDeclaredField("soundEngine");f.setAccessible(true);var en=f.get(m.getSoundManager());var g=en.getClass().getDeclaredField("instanceToChannel");g.setAccessible(true);var mp=(Map<?,?>)g.get(en);TreeMap<String,Integer> c2=new TreeMap<>();for(Object o:mp.keySet()){var si=(net.minecraft.client.resources.sounds.SoundInstance)o;c2.merge(si.getLocation()+(si.isLooping()?"*":"")+" "+o.getClass().getSimpleName(),1,Integer::sum);}int[] lim={3};for(Object h:mp.values())if(lim[0]-->0)((net.minecraft.client.sounds.ChannelAccess.ChannelHandle)h).execute(ch->{try{var q=ch.getClass().getDeclaredField("source");q.setAccessible(true);int id=q.getInt(ch);System.out.println("[probe] AL state "+Integer.toHexString(org.lwjgl.openal.AL10.alGetSourcei(id,0x1010))+" off "+org.lwjgl.openal.AL10.alGetSourcef(id,0x1024)+" err "+org.lwjgl.openal.AL10.alGetError());}catch(Throwable x){x.printStackTrace();}});System.out.println("[probe] SOUNDS "+mp.size()+" "+c2);}catch(Exception x){x.printStackTrace();}}
   case "fps"->System.out.println("[probe] FPS "+a[1]+" "+m.getFps());case "quit"->m.stop();}}
 void frame(RenderLevelStageEvent e){}

 {NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e)->{if(shot!=null){String n=shot;shot=null;Minecraft m=Minecraft.getInstance();try(var i=Screenshot.takeScreenshot(m.getMainRenderTarget())){Files.createDirectories(Path.of("/tmp/shots"));i.writeToFile(Path.of("/tmp/shots/"+n+".png"));}catch(Exception x){x.printStackTrace();}}});}
}
