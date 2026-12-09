package dev.bloodysever;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import com.cravencraft.bloodybits.entity.BloodSprayEntity;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
public final class BloodStains {
    public static final String KEY="BloodySeverStains";
    public record Stain(String joint,Vec3 point,Vec3 normal,float radius,long born,int texture){}
    public record SurfaceHit(Vec3 point,Vec3 normal){}
    /** The gameplay box is wider than skin, especially on players. Anchor decals to posed material. */
    public static SurfaceHit surface(LivingEntity entity,Vec3 start,Vec3 end){
        if(!Bones.nativeSkeleton(entity)){var hit=entity.getBoundingBox().clip(start,end);return hit.map(p->new SurfaceHit(p,start.subtract(end).normalize())).orElse(null);}
        var patch=Bones.patch(entity);var world=Bones.modelWorld(patch,1);var inverse=OpenMatrix4f.invert(world,null);if(inverse==null)return null;
        Vec3 origin=entity.position().add(0,-BodySupport.drop(entity),0),a=OpenMatrix4f.transform(inverse,start.subtract(origin)),b=OpenMatrix4f.transform(inverse,end.subtract(origin));
        Vec3 ray=b.subtract(a);double length=ray.length();if(length<1E-7)return null;Vec3 direction=ray.scale(1/length);double nearest=length+1E-6;SurfaceHit result=null;
        for(var face:CutVolumes.remaining(entity)){var t=face.triangle();double d=Bones.rayTriangle(a,direction,t.a().point(),t.b().point(),t.c().point());if(d<0 || d>nearest)continue;
            Vec3 n=t.b().point().subtract(t.a().point()).cross(t.c().point().subtract(t.a().point())).normalize();if(n.dot(direction)>0)n=n.scale(-1);nearest=d;result=new SurfaceHit(origin.add(OpenMatrix4f.transform(world,a.add(direction.scale(d)))),WeaponSlice.direction(world,n));}
        return result;
    }
    public static List<Stain> read(CompoundTag tag){List<Stain> result=new ArrayList<>();var list=tag.getList("Spots",Tag.TAG_COMPOUND);
        for(int i=0;i<Math.min(12,list.size());i++){var t=list.getCompound(i);var p=WeaponSlice.read(t);if(p!=null)result.add(new Stain(p.driver(),p.point(),p.normal(),Math.max(.06F,Math.min(.4F,t.getFloat("Radius"))),t.getLong("Born"),t.getInt("Texture")&7));}return result;}
    public static CompoundTag data(LivingEntity e){return e.getPersistentData().getCompound(KEY);}
    public static void add(LivingEntity e,Vec3 point,Vec3 normal){
        if(!(e.level() instanceof ServerLevel level) || !SeverConfig.ENTITY_BLOOD.get())return;var data=data(e);long now=level.getGameTime();if(data.contains("Last") && now-data.getLong("Last")<4)return;
        String driver="";Vec3 p=point.subtract(e.position()),n=normal;
        if(Bones.nativeSkeleton(e)){var patch=Bones.patch(e);double distance=Double.MAX_VALUE;for(var region:Limb.values()){var joint=patch.getArmature().searchJointByName(region.root);if(joint==null)continue;double d=Bones.world(patch,region.root,1).distanceToSqr(point);if(d<distance){distance=d;driver=region.root;}}
            var matrix=OpenMatrix4f.mul(Bones.modelWorld(patch,1),Bones.joint(patch,driver,1),null);var inverse=OpenMatrix4f.invert(matrix,null);if(inverse==null)return;p=OpenMatrix4f.transform(inverse,p.add(0,BodySupport.drop(e),0));n=WeaponSlice.direction(inverse,n);
        }else{p=p.yRot((float)Math.toRadians(e.yBodyRot));n=n.yRot((float)Math.toRadians(e.yBodyRot));}
        ListTag spots=new ListTag();var old=data.getList("Spots",Tag.TAG_COMPOUND);for(int i=Math.max(0,old.size()-11);i<old.size();i++)if(now-old.getCompound(i).getLong("Born")<1200)spots.add(old.getCompound(i).copy());
        var tag=new WeaponSlice(driver,p,n,0).save();tag.putFloat("Radius",.13F+level.random.nextFloat()*.12F);tag.putLong("Born",now);tag.putInt("Texture",level.random.nextInt(8));spots.add(tag);data.put("Spots",spots);data.putLong("Last",now);e.getPersistentData().put(KEY,data);sync(e);
    }
    public static void sync(LivingEntity e){if(e.level() instanceof ServerLevel level){var p=new EffectPackets.Stains(e.getId(),e.getUUID(),data(e).copy());for(var player:level.players())if(player.distanceToSqr(e)<64*64)Network.effect(player,p);}}
    public static void tick(LivingEntity e){if(e.level().isClientSide || !e.getPersistentData().contains(KEY))return;
        if(e.isInWaterRainOrBubble() || read(data(e)).stream().noneMatch(s->e.level().getGameTime()-s.born<1200)){e.getPersistentData().remove(KEY);sync(e);}}
    /** Trace real moving Bloody Bits droplets; stop at the first block or entity. */
    public static void droplet(BloodSprayEntity blood){
        if(!(blood.level() instanceof ServerLevel level) || !SeverConfig.ENTITY_BLOOD.get() || blood.getPersistentData().getBoolean("BloodySeverEntityHit"))return;
        // Close targets can be crossed before a staggered droplet's first scheduled sample.
        if(blood.getPersistentData().getBoolean("BloodySeverStainSampled") && (blood.tickCount+blood.getId())%4!=0)return;
        blood.getPersistentData().putBoolean("BloodySeverStainSampled",true);
        Vec3 start=blood.position(),end=start.add(blood.getDeltaMovement().scale(4));if(start.distanceToSqr(end)<.0001)return;
        var wall=level.clip(new net.minecraft.world.level.ClipContext(start,end,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,blood));if(wall.getType()!=HitResult.Type.MISS)end=wall.getLocation();
        LivingEntity nearest=null;SurfaceHit contact=null;double distance=Double.MAX_VALUE;
        for(var e:level.getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(.12),e->e!=blood.getOwner() && !e.isSpectator())){
            var hit=surface(e,start,end);if(hit!=null && hit.point.distanceToSqr(start)<distance){nearest=e;contact=hit;distance=hit.point.distanceToSqr(start);}}
        if(nearest!=null){add(nearest,contact.point,contact.normal);blood.getPersistentData().putBoolean("BloodySeverEntityHit",true);}
    }
}
