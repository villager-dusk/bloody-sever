package dev.bloodysever.mixin;

import com.cravencraft.bloodybits.events.BloodyBitsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Bloody Bits 1.2.1 identifies players through toString(), which misses fake players. */
@Mixin(value=BloodyBitsEvents.class,remap=false)
public abstract class BloodyBitsEventsMixin {
    @ModifyArg(method="bloodOnEntityDamage",at=@At(value="INVOKE",target="Ljava/util/List;contains(Ljava/lang/Object;)Z"),index=0)
    private static Object normalizePlayerKey(Object key){return key==null?"player":key;}
}
