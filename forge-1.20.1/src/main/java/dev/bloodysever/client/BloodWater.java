package dev.bloodysever.client;

import java.util.*;
import dev.bloodysever.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=BloodySever.ID,value=Dist.CLIENT)
public final class BloodWater {
    private record Cloud(BlockPos origin,long born,long expires,int color,float amount){}
    private record Cell(int color,float amount){}
    private static final LinkedHashMap<BlockPos,Cloud> CLOUDS=new LinkedHashMap<>();
    private static volatile Map<BlockPos,Cell> CELLS=Map.of();
    private static volatile net.minecraft.client.multiplayer.ClientLevel activeLevel;
    private static long rebuilt=-100;
    public static void receive(EffectPackets.WaterCloud packet){
        var mc=Minecraft.getInstance();if(mc.level==null || !Float.isFinite(packet.amount()) || packet.remaining()<=0)return;
        if(activeLevel!=mc.level)clear();activeLevel=mc.level;long now=mc.level.getGameTime();
        CLOUDS.put(packet.origin(),new Cloud(packet.origin(),now-Math.min(72000,Math.max(0,packet.age())),now+Math.min(BloodEffects.WATER_LIFETIME,packet.remaining()),packet.color(),Math.max(0,Math.min(1,packet.amount()))));
        while(CLOUDS.size()>128)CLOUDS.remove(CLOUDS.keySet().iterator().next());
        if(now-rebuilt>=10)rebuild();
    }
    private static void dirty(BlockPos pos){var mc=Minecraft.getInstance();if(mc.level!=null)mc.levelRenderer.setBlocksDirty(pos.getX()-1,pos.getY()-1,pos.getZ()-1,pos.getX()+1,pos.getY()+1,pos.getZ()+1);}
    public static void rebuild(){
        var mc=Minecraft.getInstance();if(mc.level==null)return;long now=mc.level.getGameTime();Map<BlockPos,Cell> previous=CELLS;Map<BlockPos,Cell> nextCells=new HashMap<>();
        CLOUDS.values().removeIf(c->c.expires<=now);
        for(var cloud:CLOUDS.values()){
            double radius=.8+Math.min(2.6,(now-cloud.born)*.025);float fade=Math.min(1,(cloud.expires-now)/100F);
            ArrayDeque<BlockPos> queue=new ArrayDeque<>();Set<BlockPos> visited=new HashSet<>();queue.add(cloud.origin);visited.add(cloud.origin);
            while(!queue.isEmpty() && visited.size()<384 && nextCells.size()<4096){
                var pos=queue.remove();if(!mc.level.hasChunkAt(pos) || !mc.level.getFluidState(pos).is(FluidTags.WATER) || pos.distSqr(cloud.origin)>radius*radius)continue;
                float amount=cloud.amount*fade*(float)Math.max(.08,1-Math.sqrt(pos.distSqr(cloud.origin))/(radius+.5));
                var old=nextCells.get(pos);if(old==null || amount>old.amount)nextCells.put(pos,new Cell(cloud.color,amount));
                for(var direction:Direction.values()){var next=pos.relative(direction);if(visited.add(next))queue.add(next);}
            }
        }
        CELLS=Map.copyOf(nextCells);Set<BlockPos> changed=new HashSet<>(previous.keySet());changed.addAll(CELLS.keySet());for(var pos:changed)if(!Objects.equals(previous.get(pos),CELLS.get(pos)))dirty(pos);rebuilt=now;
    }
    public static int tint(BlockAndTintGetter view,BlockPos pos,int vanilla){
        var mc=Minecraft.getInstance();if(mc.level==null || activeLevel!=mc.level)return vanilla;
        var cell=CELLS.get(pos);return cell==null?vanilla:blend(vanilla,cell.color,Math.min(.95F,.35F+cell.amount*.6F)*cell.amount);
    }
    public static int blend(int original,int blood,float amount){int r=(int)(((original>>16)&255)*(1-amount)+((blood>>16)&255)*amount),g=(int)(((original>>8)&255)*(1-amount)+((blood>>8)&255)*amount),b=(int)((original&255)*(1-amount)+(blood&255)*amount);return (r<<16)|(g<<8)|b;}
    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor event){var mc=Minecraft.getInstance();if(mc.level==null || !mc.level.getFluidState(event.getCamera().getBlockPosition()).is(FluidTags.WATER))return;var cell=CELLS.get(event.getCamera().getBlockPosition());if(cell==null)return;float a=Math.min(.85F,cell.amount*.8F);event.setRed(event.getRed()*(1-a)+.38F*a);event.setGreen(event.getGreen()*(1-a)+.008F*a);event.setBlue(event.getBlue()*(1-a)+.012F*a);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();if(mc.level==null || activeLevel!=null && mc.level!=activeLevel){clear();return;}if(mc.level.getGameTime()-rebuilt>=20)rebuild();}
    public static void clear(){var previous=new HashSet<>(CELLS.keySet());CLOUDS.clear();CELLS=Map.of();previous.forEach(BloodWater::dirty);activeLevel=null;rebuilt=-100;}
    public static int cells(){return CELLS.size();}
}

