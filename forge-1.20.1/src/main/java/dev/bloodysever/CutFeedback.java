package dev.bloodysever;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
/** Called once only after a real material split, for both live bodies and corpses. */
public final class CutFeedback {
    public static void success(ServerLevel level,Vec3 point,LivingEntity attacker,LivingEntity victim){
        if(victim!=null)BloodStains.add(victim,point,attacker==null?new Vec3(0,0,1):attacker.getEyePosition().subtract(point).normalize());
        if(SeverConfig.CUT_SOUND.get()){
            level.playSound(null,point.x,point.y,point.z,yesman.epicfight.gameasset.EpicFightSounds.BLADE_HIT.get(),SoundSource.PLAYERS,.95F,.72F+level.random.nextFloat()*.16F);
            level.playSound(null,point.x,point.y,point.z,net.minecraft.sounds.SoundEvents.SLIME_BLOCK_BREAK,SoundSource.PLAYERS,.65F,.65F+level.random.nextFloat()*.2F);
        }
        if(attacker!=null){
            if(SeverConfig.CUT_HITSTOP.get())HitStop.apply(attacker,2);
            var packet=new EffectPackets.Impact(point,attacker.getId(),SeverConfig.CUT_SHAKE.get(),SeverConfig.CUT_HITSTOP.get(),level.random.nextLong());
            for(var player:level.players())if(player==attacker || player.distanceToSqr(point)<36)Network.effect(player,packet);
        }
    }
}
