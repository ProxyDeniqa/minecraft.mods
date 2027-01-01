package com.proxydeniqa.mechforge;
import net.minecraft.core.BlockPos;import net.minecraft.server.level.*;
/** Only for tests, never shipped. */
public class DevKit{
 static Mech m(ServerPlayer p){return Garage.mech(p.serverLevel(),p.getUUID());}
 public static void run(ServerPlayer p,String[] a)throws Exception{
  switch(a[0]){
   case "build"->{BlockPos h=p.blockPosition().offset(0,0,-3);p.serverLevel().setBlockAndUpdate(h,MechForgeMod.HANGAR.get().defaultBlockState());
     int[] v=new int[8];for(int i=0;i<8;i++)v[i]=Integer.parseInt(a[1].substring(i,i+1));
     Garage.assemble(p,h,new Build(v[0],v[1],v[2],v[3],v[4],v[6],v[7],0,0x7B3FD6,0x2B2E38,0xFF4FD8),"dev");System.out.println("[dev] build "+a[1]+" -> "+m(p));}
   case "shaft"->{var L=p.serverLevel();int cx=p.getBlockX(),cy=p.getBlockY(),cz=p.getBlockZ(),R=Integer.parseInt(a[1]),H=Integer.parseInt(a[2]);var B=net.minecraft.world.level.block.Blocks.class;var r=new java.util.Random(4);
     var st=new net.minecraft.world.level.block.state.BlockState[]{net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),net.minecraft.world.level.block.Blocks.ANDESITE.defaultBlockState(),net.minecraft.world.level.block.Blocks.DEEPSLATE.defaultBlockState(),net.minecraft.world.level.block.Blocks.MOSS_BLOCK.defaultBlockState(),net.minecraft.world.level.block.Blocks.TUFF.defaultBlockState()};
     for(int y=-2;y<H;y++)for(int x=-R-5;x<=R+5;x++)for(int z=-R-5;z<=R+5;z++){double an=Math.atan2(z,x),d=Math.hypot(x,z),e=R*(1+.07*Math.sin(an*3+1)+.05*Math.sin(an*7)+.03*Math.sin(an*13+2))+1.6*Math.sin(y*.21+an*4);
      double sp=((an/(2*Math.PI)+.5)*22+y)%22;boolean ledge=y>3&&sp<2.2&&d>e-7-2*Math.sin(an*9);boolean floor=y<0||y<(d-e+9)*.45;
      if(d>e+4)continue;boolean solid=d>e||ledge||floor;if(!solid)continue;double n=Math.sin(x*.4+y*.3)+Math.cos(z*.37-y*.21)+r.nextDouble()*.7;
      L.setBlock(new BlockPos(cx+x,cy+y,cz+z),(ledge&&sp>1.2||floor&&y>=-1&&n>0.4&&d<e)?st[3]:n>1.2?st[1]:n<-1?st[2]:n<-.4?st[4]:st[0],2);}
     System.out.println("[dev] shaft done");}
   case "spawn"->{var L=p.serverLevel();var t=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.parse(a[1]));var e=t.create(L);e.moveTo(p.getX()+Double.parseDouble(a[2]),p.getY(),p.getZ()+Double.parseDouble(a[3]),Float.parseFloat(a[4]),0);((net.minecraft.world.entity.Mob)e).setPersistenceRequired();L.addFreshEntity(e);}
   case "climb"->{for(var e:p.serverLevel().getEntities(p,p.getBoundingBox().inflate(20)))if(e.getClass().getSimpleName().equals("Beast")){var f=e.getClass().getDeclaredField("CLIMBS");f.setAccessible(true);((net.minecraft.world.entity.Mob)e).setNoAi(true);e.setNoGravity(true);((net.minecraft.network.syncher.SynchedEntityData)e.getEntityData()).set((net.minecraft.network.syncher.EntityDataAccessor<Boolean>)f.get(null),true);System.out.println("[dev] climbs");}}
   case "up"->{for(var e:p.serverLevel().getEntities(p,p.getBoundingBox().inflate(20)))if(e.getClass().getSimpleName().equals("Beast"))e.setPos(e.getX(),e.getY()+0.07,e.getZ());}
   case "bang"->p.serverLevel().playSound(null,p.getX(),p.getY(),p.getZ(),net.minecraft.sounds.SoundEvents.ANVIL_LAND,net.minecraft.sounds.SoundSource.PLAYERS,1F,1F);
   case "e"->{Mech x=m(p);var q=Mech.class.getDeclaredField("ENERGY");q.setAccessible(true);x.getEntityData().set((net.minecraft.network.syncher.EntityDataAccessor<Float>)q.get(null),Float.parseFloat(a[1]));}
   case "tank"->{Mech x=m(p);System.out.println("[probe] TANK "+a[1]+" "+x.energy()+" / "+x.build().energy()+" at "+x.blockPosition());}
   case "use"->{Mech x=m(p);var h=net.minecraft.world.InteractionHand.MAIN_HAND;var it=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(a[1]));p.setItemInHand(h,new net.minecraft.world.item.ItemStack(it,2));System.out.println("[probe] USE "+a[1]+" "+x.interact(p,h));p.setItemInHand(h,net.minecraft.world.item.ItemStack.EMPTY);}
   case "park"->{Mech x=m(p);x.moveTo(Double.parseDouble(a[1]),Double.parseDouble(a[2]),Double.parseDouble(a[3]),Float.parseFloat(a[4]),0);}
   case "beast"->{Mech x=m(p);for(var e:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,x.getBoundingBox().inflate(80)))if(e.getClass().getSimpleName().equals("Beast"))System.out.println("[probe] BEAST "+a[1]+" to robot "+e.distanceTo(x));}
   case "click"->{var L=p.serverLevel();BlockPos b=new BlockPos(Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]));var s=L.getBlockState(b);var r=s.useWithoutItem(L,p,new net.minecraft.world.phys.BlockHitResult(b.getCenter(),net.minecraft.core.Direction.UP,b,false));System.out.println("[probe] CLICK "+s+" -> "+r+" -> "+L.getBlockState(b)+" items "+L.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(b).inflate(2)).stream().map(i->i.getItem().toString()).toList());}
   case "see"->{BlockPos b=new BlockPos(Integer.parseInt(a[1]),Integer.parseInt(a[2]),Integer.parseInt(a[3]));System.out.println("[probe] SEE "+p.serverLevel().getBlockState(b));}
   case "me"->{var L=p.serverLevel();Mech x=m(p);System.out.println("[probe] ME "+a[1]+" "+L.dimension().location()+" "+p.blockPosition()+" hp "+p.getHealth()+" in "+(p.getVehicle()==null?"-":p.getVehicle().getClass().getSimpleName()+" "+p.getVehicle().position())+" garage "+(x==null?"none":x.energy()+" hp"+x.getHealth()));}
   case "ride"->{Mech x=m(p);System.out.println("[dev] ride "+p.startRiding(x,true)+" asm="+x.isAssembling());}
   case "order"->{Mech x=m(p);x.order(p,Integer.parseInt(a[1]));System.out.println("[dev] order "+a[1]+" skill="+x.skill()+" age="+x.skillAge()+" e="+x.energy());}
   case "fill"->{Mech x=m(p);var f=Mech.class.getDeclaredField("CHARGE");f.setAccessible(true);x.getEntityData().set((net.minecraft.network.syncher.EntityDataAccessor<Float>)f.get(null),1F);for(var q:Mech.class.getDeclaredFields())if(q.getName().equals("ENERGY")){q.setAccessible(true);var k=(net.minecraft.network.syncher.EntityDataAccessor)q.get(null);System.out.println("[dev] energy was "+x.getEntityData().get(k));}}
   case "stat"->{Mech x=m(p);System.out.println("[dev] stat pos="+x.position()+" ride="+p.getVehicle()+" hp="+x.getHealth()+" skill="+x.skill()+" fly="+x.isFlying()+" broken="+x.isBroken());}
   case "hurt"->{Mech x=m(p);var z=net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());z.moveTo(x.getX()+4,x.getY(),x.getZ());System.out.println("[dev] hurt "+x.hurt(p.damageSources().mobAttack(z),Float.parseFloat(a[1]))+" hp="+x.getHealth());}
  }}
}
