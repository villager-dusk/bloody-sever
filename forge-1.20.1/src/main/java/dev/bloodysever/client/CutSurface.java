package dev.bloodysever.client;

import dev.bloodysever.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import yesman.epicfight.api.client.forgeevent.PrepareModelEvent;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

@Mod.EventBusSubscriber(modid=BloodySever.ID,value=Dist.CLIENT)
public final class CutSurface {
    private static final ResourceLocation TEXTURE=new ResourceLocation(BloodySever.ID,"textures/entity/cut.png");
    @SubscribeEvent public static void prepare(PrepareModelEvent e){
        RenderContext.skin(e.getMesh());
        var p=e.getEntityPatch();int mask=Wounds.mask(p.getOriginal());if(mask==0)return;
        for(Limb l:Limb.values())if((mask&l.bit())!=0){
            if(WeaponSlice.get(p.getOriginal(),l)!=null)continue;
            draw(e.getPoseStack(),e.getBuffer(),CutGeometry.frame(p,l,e.getPartialTicks(),false),e.getPackedLight());
        }
    }
    public static void draw(PoseStack s,MultiBufferSource buffers,CutGeometry.Frame frame,int light){
        Vec3 n=frame.normal(),center=frame.center().add(n.scale(.003));
        Vec3 u=frame.u(),v=frame.v();
        VertexConsumer out=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Vec3[] points={center.subtract(u).subtract(v),center.add(u).subtract(v),center.add(u).add(v),center.subtract(u).add(v)};
        for(int i=0;i<4;i++){var pos=points[i];out.vertex(s.last().pose(),(float)pos.x,(float)pos.y,(float)pos.z).color(255,255,255,255).uv(i==0 || i==3?0:1,i<2?0:1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(s.last().normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();}
    }
    public static void draw(PoseStack s,MultiBufferSource buffers,Vec3 center,Vec3 normal,Limb l,int light,double scale){
        Vec3 n=normal.normalize();if(n.lengthSqr()<.01)return;
        Vec3 u=n.cross(Math.abs(n.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        Vec3 v=n.cross(u).normalize();
        double radius=(l==Limb.HEAD?.14:l==Limb.LEFT_ARM || l==Limb.RIGHT_ARM?.115:.13)*scale;
        center=center.add(n.scale(.006));
        VertexConsumer out=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Vec3[] points={center.add(u.scale(-radius)).add(v.scale(-radius)),center.add(u.scale(radius)).add(v.scale(-radius)),center.add(u.scale(radius)).add(v.scale(radius)),center.add(u.scale(-radius)).add(v.scale(radius))};
        for(int i=0;i<4;i++){var pos=points[i];out.vertex(s.last().pose(),(float)pos.x,(float)pos.y,(float)pos.z).color(255,255,255,255).uv(i==0 || i==3?0:1,i<2?0:1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(s.last().normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();}
    }
}
