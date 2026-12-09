package dev.bloodysever.client;

import java.util.*;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.bloodysever.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=BloodySever.ID,value=Dist.CLIENT)
public final class ScreenBlood {
    private record Drop(float x,float y,float size,float opacity,float drip,int texture,int color,long born,int life){}
    private static final List<Drop> DROPS=new ArrayList<>();
    private static net.minecraft.client.multiplayer.ClientLevel level;
    private static final ResourceLocation[] TEXTURES=new ResourceLocation[8];
    static {for(int i=0;i<8;i++)TEXTURES[i]=new ResourceLocation("bloodybits","textures/entity/blood_spatter/spatter_"+i+".png");}
    public static void receive(EffectPackets.Splatter packet){
        var mc=Minecraft.getInstance();if(mc.level==null || mc.player==null || !Float.isFinite(packet.strength()))return;
        if(level!=mc.level)clear();level=mc.level;
        float strength=Math.max(0,Math.min(1,packet.strength()));var random=new Random(packet.seed());
        Vec3 to=packet.origin().subtract(mc.gameRenderer.getMainCamera().getPosition()).normalize(),look=mc.player.getLookAngle(),right=look.cross(new Vec3(0,1,0)).normalize(),up=right.cross(look).normalize();
        float cx=(float)(.5+to.dot(right)*.26),cy=(float)(.5-to.dot(up)*.23);long now=mc.level.getGameTime();
        for(int i=0;i<2+(int)(strength*9);i++){
            while(DROPS.size()>=72)DROPS.remove(0);
            DROPS.add(new Drop(Math.max(.02F,Math.min(.98F,cx+(float)random.nextGaussian()*.23F)),Math.max(.02F,Math.min(.96F,cy+(float)random.nextGaussian()*.22F)),.025F+random.nextFloat()*(.05F+strength*.12F),.3F+strength*.45F,.007F+random.nextFloat()*.012F,random.nextInt(8),packet.color(),now,100+random.nextInt(100)));
        }
    }
    public static void render(GuiGraphics graphics,float partial,int width,int height){
        var mc=Minecraft.getInstance();if(mc.level==null || mc.options.hideGui || mc.player==null || mc.player.isSpectator())return;
        long now=mc.level.getGameTime();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        try{for(var drop:DROPS){
            float age=now-drop.born+partial;if(age<0 || age>drop.life)continue;
            float fade=Math.min(1,Math.max(0,(drop.life-age)/40F)),scale=drop.size*Math.min(width,height)/32F;
            var pose=graphics.pose();pose.pushPose();pose.translate(drop.x*width,drop.y*height+Math.min(.08F,age*drop.drip/20F)*height,0);pose.scale(scale,scale,1);pose.translate(-16,-16,0);
            int color=drop.color;RenderSystem.setShaderColor(((color>>16)&255)/255F,((color>>8)&255)/255F,(color&255)/255F,drop.opacity*fade);
            graphics.blit(TEXTURES[drop.texture],0,0,32,32,0,0,32,32,32,32);pose.popPose();
        }}finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();if(mc.level==null || level!=null && mc.level!=level){clear();return;}long now=mc.level.getGameTime();DROPS.removeIf(d->now-d.born>d.life);}
    public static int count(){return DROPS.size();}
    public static void clear(){DROPS.clear();level=null;}
}
