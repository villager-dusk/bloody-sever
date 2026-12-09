package dev.bloodysever.client;

import java.util.*;
import dev.bloodysever.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

@Mod.EventBusSubscriber(modid=BloodySever.ID,value=Dist.CLIENT)
public final class ClientState {
    private static final Map<UUID,Integer> PENDING=new LinkedHashMap<>();
    public static void receive(Network.State s){
        var level=Minecraft.getInstance().level;if(level==null)return;
        var e=level.getEntity(s.id());
        if(e instanceof LivingEntity v && v.getUUID().equals(s.uuid())){Wounds.data(v).putInt("Missing",s.mask());Wounds.data(v).remove("VisualDrop");v.refreshDimensions();}
        else {if(PENDING.size()>2048)PENDING.clear();PENDING.put(s.uuid(),s.mask());}
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){if(e.getLevel().isClientSide && e.getEntity() instanceof LivingEntity v){Integer mask=PENDING.remove(v.getUUID());if(mask!=null){Wounds.data(v).putInt("Missing",mask);v.refreshDimensions();}}}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){PENDING.clear();}
}

