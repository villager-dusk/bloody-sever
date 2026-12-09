package dev.bloodysever;

import java.util.UUID;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.nio.FloatBuffer;
import net.minecraft.nbt.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import yesman.epicfight.api.utils.math.OpenMatrix4f;

public class SeveredLimb extends Entity implements IEntityAdditionalSpawnData {
    public Limb limb=Limb.LEFT_ARM;
    public ResourceLocation sourceType=new ResourceLocation("minecraft","zombie");
    public UUID sourceUuid;
    public boolean baby;
    /** Visual equipment at the instant of severing; never creates item drops. */
    public final Map<EquipmentSlot,net.minecraft.world.item.ItemStack> armor=new java.util.EnumMap<>(EquipmentSlot.class);
    public OpenMatrix4f[] frozen=new OpenMatrix4f[0];
    public Vec3 cutOffset=Vec3.ZERO, normal=new Vec3(0,1,0);
    public Vec3 cutU=new Vec3(.123,0,0),cutV=new Vec3(0,0,.123);
    public int age;
    public boolean vanillaFallback;
    public Vec3 fallbackSourceOffset=Vec3.ZERO;
    public float fallbackYaw;
    public double fallbackBodyDrop;
    public double pivotHeight;
    private float spinYaw=7,spinPitch=9;
    private int interpolationSteps;
    private double targetX,targetY,targetZ;
    private float targetYaw,targetPitch;
    private final Map<UUID,Vec3> previousPlayerPositions=new HashMap<>();
    private LivingEntity bloodOwner;
    public SeveredLimb(EntityType<? extends SeveredLimb> type,Level level) { super(type,level); }
    public void initialize(LivingEntity source,Limb limb,Vec3 cut,Vec3 outward) {
        this.limb=limb; sourceType=EntityType.getKey(source.getType());sourceUuid=source.getUUID();baby=source.isBaby();bloodOwner=source;
        armor.clear();
        for(EquipmentSlot slot:EquipmentSlot.values())if(slot.getType()==EquipmentSlot.Type.ARMOR)
            armor.put(slot,source.getItemBySlot(slot).copy());
        var p=Bones.patch(source);
        vanillaFallback=!Bones.nativeSkeleton(source);
        Vec3 center=vanillaFallback?FallbackAnatomy.center(source,limb):Bones.limbCenter(p,limb,1);
        pivotHeight=.15;
        setPos(center.add(0,-pivotHeight,0));
        normal=outward.scale(-1);cutOffset=cut.subtract(center);
        var frame=BodySupport.cut(source,limb,1,true);
        cutU=frame.u();cutV=frame.v();
        if(vanillaFallback){fallbackSourceOffset=source.position().subtract(center);fallbackYaw=source.yBodyRot;fallbackBodyDrop=BodySupport.drop(source);return;}
        var pose=p.getArmature().getPoseAsTransformMatrix(p.getArmature().getPose(1));
        var model=Bones.modelWorld(p,1);
        Vec3 offset=source.position().add(0,-BodySupport.drop(source),0).subtract(center);
        var translate=OpenMatrix4f.createTranslation((float)offset.x,(float)offset.y,(float)offset.z);
        frozen=new OpenMatrix4f[pose.length];
        for(int i=0;i<pose.length;i++) frozen[i]=OpenMatrix4f.mul(OpenMatrix4f.mul(translate,model,null),pose[i],null);
    }
    public boolean grounded(){return onGround;}
    @Override protected void defineSynchedData() {}
    @Override public void tick() {
        super.tick();age++;
        if(level.isClientSide){
            // Physics is server-owned; interpolate tracked movement instead of
            // applying a second, divergent simulation on every client.
            if(interpolationSteps>0){
                double f=1.0/interpolationSteps;
                setPos(getX()+(targetX-getX())*f,getY()+(targetY-getY())*f,getZ()+(targetZ-getZ())*f);
                setYRot(net.minecraft.util.Mth.rotLerp((float)f,getYRot(),targetYaw));
                setXRot(net.minecraft.util.Mth.rotLerp((float)f,getXRot(),targetPitch));
                interpolationSteps--;
            }
            return;
        }
        {
            var nearby=level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class,getBoundingBox().inflate(1.2));
            var present=new HashSet<UUID>();
            for(var player:nearby){present.add(player.getUUID());interactWithPlayer(player);}
            previousPlayerPositions.keySet().retainAll(present);
            Vec3 velocity=getDeltaMovement();
            if(!isNoGravity())velocity=velocity.add(0,isInWater()?.015:-.04,0);
            move(MoverType.SELF,velocity);
            double vx=velocity.x,vy=velocity.y,vz=velocity.z;
            if(horizontalCollision){
                Vec3 actual=getDeltaMovement();
                if(Math.abs(actual.x)<1.0E-7 && Math.abs(vx)>1.0E-7)vx=-vx*.28;
                if(Math.abs(actual.z)<1.0E-7 && Math.abs(vz)>1.0E-7)vz=-vz*.28;
                spinYaw=-spinYaw*.6F;
            }
            if(onGround){
                vy=Math.abs(vy)>.12?-vy*.22:0;
                vx*=.76;vz*=.76;spinYaw*=.76F;spinPitch*=.76F;
            }else{vx*=.985;vz*=.985;spinYaw*=.995F;spinPitch*=.995F;}
            if(isInWater()){vx*=.8;vy*=.8;vz*=.8;spinPitch*=.8F;spinYaw*=.8F;}
            if(vx*vx+vz*vz<.000004 && onGround){vx=0;vz=0;}
            setDeltaMovement(vx,vy,vz);
            setYRot(getYRot()+spinYaw);setXRot(getXRot()+spinPitch);
            if(age>=SeverConfig.LIMB_LIFETIME.get()){discard();return;}
            if(isBleeding() && age%4==0 && sourceUuid!=null) {
                LivingEntity owner=sourceUuid!=null && ((ServerLevel)level).getEntity(sourceUuid) instanceof LivingEntity e?e:bloodOwner;
                if(owner==null){Entity preview=EntityType.byString(sourceType.toString()).map(t->t.create(level)).orElse(null);if(preview instanceof LivingEntity living)owner=bloodOwner=living;}
                if(owner!=null) Blood.spray((ServerLevel)level,owner,position().add(0,pivotHeight,0).add(rotated(cutOffset,1)),rotated(normal,1),1,.2*(1-.45*age/SeverConfig.BLEED_TICKS.get()));
            }
        }
    }
    public boolean isBleeding(){return age<SeverConfig.BLEED_TICKS.get();}
    /** Sample actual player displacement: server player velocity may be zero. */
    public void interactWithPlayer(net.minecraft.world.entity.player.Player player){
        Vec3 old=previousPlayerPositions.put(player.getUUID(),player.position());
        if(old==null || player.isSpectator() || !player.isAlive() || !player.getBoundingBox().intersects(getBoundingBox().inflate(.18,.05,.18)))return;
        Vec3 movement=player.position().subtract(old).multiply(1,0,1);
        // Teleports are not physical kicks.
        if(movement.lengthSqr()<1.0E-6 || movement.lengthSqr()>1)return;
        Vec3 away=position().subtract(player.position()).multiply(1,0,1);
        if(away.lengthSqr()<.0001)away=movement;
        away=away.normalize();double closing=movement.dot(away);
        if(closing<=.0001)return;
        Vec3 impulse=away.scale(closing*.85).add(movement.scale(.35));
        Vec3 result=getDeltaMovement().add(impulse.x,onGround?.035:0,impulse.z);
        double speed=Math.sqrt(result.x*result.x+result.z*result.z);
        if(speed>.65)result=new Vec3(result.x*.65/speed,result.y,result.z*.65/speed);
        setDeltaMovement(result);
        spinYaw+=(float)(impulse.x*80+impulse.z*45);
        spinPitch+=(float)(impulse.length()*75);
        spinYaw=net.minecraft.util.Mth.clamp(spinYaw,-24,24);spinPitch=net.minecraft.util.Mth.clamp(spinPitch,-24,24);
        hurtMarked=true;
    }
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps,boolean teleport){
        targetX=x;targetY=y;targetZ=z;targetYaw=yaw;targetPitch=pitch;
        interpolationSteps=teleport?1:Math.max(1,Math.min(steps,5));
    }
    public Vec3 rotated(Vec3 v,float partial) {
        float yaw=(float)Math.toRadians(net.minecraft.util.Mth.rotLerp(partial,yRotO,getYRot()));
        float pitch=(float)Math.toRadians(net.minecraft.util.Mth.rotLerp(partial,xRotO,getXRot()));
        double cy=Math.cos(yaw),sy=Math.sin(yaw),cx=Math.cos(pitch),sx=Math.sin(pitch);
        double y=v.y*cx-v.z*sx,z=v.y*sx+v.z*cx;
        return new Vec3(v.x*cy+z*sy,y,-v.x*sy+z*cy);
    }
    @Override public Packet<?> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    private static void vec(CompoundTag t,String key,Vec3 v){var a=new ListTag();a.add(DoubleTag.valueOf(v.x));a.add(DoubleTag.valueOf(v.y));a.add(DoubleTag.valueOf(v.z));t.put(key,a);}
    private static Vec3 vec(CompoundTag t,String key){var a=t.getList(key,Tag.TAG_DOUBLE);return a.size()==3?new Vec3(a.getDouble(0),a.getDouble(1),a.getDouble(2)):Vec3.ZERO;}
    @Override protected void addAdditionalSaveData(CompoundTag t){
        var equipment=new CompoundTag();
        armor.forEach((slot,stack)->{if(!stack.isEmpty())equipment.put(slot.getName(),stack.save(new CompoundTag()));});
        t.put("Armor",equipment);
        t.putInt("Limb",limb.ordinal());t.putString("SourceType",sourceType.toString());if(sourceUuid!=null)t.putUUID("Source",sourceUuid);
        t.putBoolean("Baby",baby);t.putInt("Age",age);vec(t,"Cut",cutOffset);vec(t,"Normal",normal);vec(t,"CutU",cutU);vec(t,"CutV",cutV);
        t.putDouble("PivotHeight",pivotHeight);t.putFloat("SpinYaw",spinYaw);t.putFloat("SpinPitch",spinPitch);
        t.putBoolean("VanillaFallback",vanillaFallback);
        vec(t,"FallbackOffset",fallbackSourceOffset);t.putFloat("FallbackYaw",fallbackYaw);t.putDouble("FallbackDrop",fallbackBodyDrop);
        ListTag matrices=new ListTag();
        for(var m:frozen){ListTag a=new ListTag();for(float f:MatrixIO.values(m))a.add(FloatTag.valueOf(f));matrices.add(a);}t.put("Matrices",matrices);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t){
        armor.clear();var equipment=t.getCompound("Armor");
        for(EquipmentSlot slot:EquipmentSlot.values())if(slot.getType()==EquipmentSlot.Type.ARMOR && equipment.contains(slot.getName(),Tag.TAG_COMPOUND))
            armor.put(slot,net.minecraft.world.item.ItemStack.of(equipment.getCompound(slot.getName())));
        limb=Limb.values()[Math.max(0,Math.min(4,t.getInt("Limb")))];
        var id=ResourceLocation.tryParse(t.getString("SourceType"));if(id!=null)sourceType=id;
        sourceUuid=t.hasUUID("Source")?t.getUUID("Source"):null;baby=t.getBoolean("Baby");age=t.getInt("Age");
        pivotHeight=t.getDouble("PivotHeight");spinYaw=t.getFloat("SpinYaw");spinPitch=t.getFloat("SpinPitch");
        vanillaFallback=t.getBoolean("VanillaFallback");
        fallbackSourceOffset=vec(t,"FallbackOffset");fallbackYaw=t.getFloat("FallbackYaw");fallbackBodyDrop=t.getDouble("FallbackDrop");
        cutOffset=vec(t,"Cut");normal=vec(t,"Normal");var a=t.getList("Matrices",Tag.TAG_LIST);
        if(t.contains("CutU"))cutU=vec(t,"CutU");if(t.contains("CutV"))cutV=vec(t,"CutV");
        frozen=new OpenMatrix4f[Math.min(256,a.size())];
        for(int i=0;i<frozen.length;i++){var row=(ListTag)a.get(i);float[] f=new float[16];for(int j=0;j<16 && j<row.size();j++)f[j]=row.getFloat(j);frozen[i]=MatrixIO.read(f);}
    }
    @Override public void writeSpawnData(FriendlyByteBuf b){CompoundTag t=new CompoundTag();addAdditionalSaveData(t);b.writeNbt(t);}
    @Override public void readSpawnData(FriendlyByteBuf b){var t=b.readNbt();if(t!=null)readAdditionalSaveData(t);}
}


