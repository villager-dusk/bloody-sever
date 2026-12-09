package dev.bloodysever;

import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import com.cravencraft.bloodybits.entity.custom.BloodSprayEntity;
import com.cravencraft.bloodybits.registries.EntityRegistry;
import com.cravencraft.bloodybits.config.CommonConfig;

public final class Blood {
    private static final Map<ServerLevel,ArrayDeque<BloodSprayEntity>> ACTIVE=new WeakHashMap<>();
    public static void unload(ServerLevel level){ACTIVE.remove(level);}
    static String ownerKey(LivingEntity owner){
        // Players deliberately return null from getEncodeId(). Bloody Bits
        // uses the literal "player" for their blacklist and blood-color key.
        if(owner instanceof net.minecraft.world.entity.player.Player)return "player";
        var id=net.minecraft.world.entity.EntityType.getKey(owner.getType());
        return id==null?"":id.toString();
    }
    public static void spray(ServerLevel level,LivingEntity owner,Vec3 pos,Vec3 direction,int count,double speed) {
        if(owner==null || CommonConfig.blackListEntities().contains(ownerKey(owner))) return;
        var list=ACTIVE.computeIfAbsent(level,k->new ArrayDeque<>());
        list.removeIf(e->e.isRemoved());
        int cap=Math.min(SeverConfig.MAX_BLOOD.get(),CommonConfig.maxSpatters());
        if(cap<=0) return;
        for(int i=0;i<count*SeverConfig.BLOOD_MULTIPLIER.get();i++) {
            while(list.size()>=cap) { var old=list.removeFirst(); if(!old.isRemoved()) old.discard(); }
            var blood=new BloodSprayEntity(EntityRegistry.BLOOD_SPRAY.get(),owner,level);
            blood.setPos(pos); blood.previousPosition=pos;
            Vec3 jitter=new Vec3(level.random.nextGaussian(),level.random.nextGaussian(),level.random.nextGaussian()).scale(.09);
            blood.setDeltaMovement(direction.scale(speed*(.75+level.random.nextDouble()*.5)).add(jitter));
            if(level.addFreshEntity(blood)) {
                list.add(blood);
                // 1.19.2 Bloody Bits sends ownership separately from its spawn
                // packet; clients need it for configured blood colors/solidity.
                com.cravencraft.bloodybits.network.BloodyBitsPacketHandler.INSTANCE.send(
                    net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->blood),
                    new com.cravencraft.bloodybits.network.messages.EntityMessage(blood.getId(),owner.getId()));
            }
        }
    }
}

