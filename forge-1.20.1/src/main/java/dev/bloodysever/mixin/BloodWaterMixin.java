package dev.bloodysever.mixin;

import com.cravencraft.bloodybits.entity.BloodSprayEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=BloodSprayEntity.class,remap=false)
public abstract class BloodWaterMixin {
    @Inject(method={"tick","m_8119_"},at=@At("HEAD"))
    private void bloodEnteredWater(CallbackInfo ci){var blood=(BloodSprayEntity)(Object)this;dev.bloodysever.BloodEffects.waterTick(blood);dev.bloodysever.BloodStains.droplet(blood);}
}
