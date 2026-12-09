package dev.bloodysever.client;
import java.util.*;
import dev.bloodysever.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
@Mod.EventBusSubscriber(modid=BloodySever.ID,value=Dist.CLIENT)
public final class StainRenderer {
    private static final Map<UUID,EffectPackets.Stains> PENDING=new LinkedHashMap<>();
    public static void receive(EffectPackets.Stains p){var level=Minecraft.getInstance().level;if(level==null)return;var e=level.getEntity(p.id());if(e instanceof LivingEntity v && v.getUUID().equals(p.uuid()))v.getPersistentData().put(BloodStains.KEY,p.data().copy());else{if(PENDING.size()>256)PENDING.clear();PENDING.put(p.uuid(),p);}}
    @SubscribeEvent public static void join(net.minecraftforge.event.entity.EntityJoinLevelEvent e){if(e.getLevel().isClientSide && e.getEntity() instanceof LivingEntity v){var p=PENDING.remove(v.getUUID());if(p!=null)v.getPersistentData().put(BloodStains.KEY,p.data().copy());}}
    @SubscribeEvent public static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){PENDING.clear();}
    public static void draw(List<CutMesh.Face> faces,PoseStack stack,MultiBufferSource buffers,boolean quads,int light,Armature arm,OpenMatrix4f[] poses,CompoundTag tag){
        var level=Minecraft.getInstance().level;if(level==null || tag.isEmpty())return;
        for(var s:BloodStains.read(tag)){
            long age=level.getGameTime()-s.born();if(age>=1200 || age<0)continue;var joint=arm.searchJointByName(s.joint());if(joint==null || joint.getId()>=poses.length)continue;
            Vec3 center=OpenMatrix4f.transform(poses[joint.getId()],s.point()),n=WeaponSlice.direction(poses[joint.getId()],s.normal());
            drawAt(faces,stack,buffers,quads,light,s,center,n,age);
        }
    }
    public static void drawAt(List<CutMesh.Face> faces,PoseStack stack,MultiBufferSource buffers,boolean quads,int light,BloodStains.Stain s,Vec3 center,Vec3 n,long age){
            if(age>=1200 || age<0)return;
            Vec3 u=n.cross(Math.abs(n.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize(),v=n.cross(u).normalize();
            var texture=new ResourceLocation("bloodybits","textures/entity/blood_spatter/spatter_"+s.texture()+".png");var type=RenderType.entityTranslucent(texture);if(!quads)type=yesman.epicfight.client.renderer.EpicFightRenderTypes.getTriangulated(type);var out=buffers.getBuffer(type);
            for(var face:faces){if(face.cap())continue;var t=face.triangle();if(t.a().normal().add(t.b().normal()).add(t.c().normal()).dot(n)<.15)continue;
                List<PlanarCut.Vertex> polygon=new ArrayList<>(List.of(t.a(),t.b(),t.c()));
                for(Vec3 axis:List.of(u,u.scale(-1),v,v.scale(-1),n,n.scale(-1))){double depth=Math.abs(axis.dot(n))>.9?.18:s.radius();polygon=clip(polygon,new PlanarCut.Plane(center.add(axis.scale(depth)),axis.scale(-1)));if(polygon.size()<3)break;}
                if(polygon.size()<3)continue;List<PlanarCut.Vertex> projected=new ArrayList<>();for(var vertex:polygon){Vec3 d=vertex.point().subtract(center);projected.add(new PlanarCut.Vertex(vertex.point().add(vertex.normal().scale(.0025)),vertex.normal(),.5+d.dot(u)/(2*s.radius()),.5-d.dot(v)/(2*s.radius())));}
                float fade=age<1000?1:(1200-age)/200F;for(var triangle:PlanarCut.triangles(projected))SliceRenderer.emitStain(out,stack,triangle,quads,light,fade);
            }
    }
    private static List<PlanarCut.Vertex> clip(List<PlanarCut.Vertex> input,PlanarCut.Plane plane){List<PlanarCut.Vertex> result=new ArrayList<>();if(input.isEmpty())return result;
        for(int i=0;i<input.size();i++){var a=input.get((i+input.size()-1)%input.size());var b=input.get(i);double da=plane.distance(a.point()),db=plane.distance(b.point());if((da>=0)!=(db>=0))result.add(a.lerp(b,da/(da-db)));if(db>=0)result.add(b);}return result;}
}
