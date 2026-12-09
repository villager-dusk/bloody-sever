package dev.bloodysever.mixin;

import dev.bloodysever.*;
import dev.bloodysever.client.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import yesman.epicfight.api.client.model.AnimatedMesh;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=WearableItemLayer.class,remap=false)
public abstract class WearableArmorMixin {
    @Inject(method="getArmorModel",at=@At("RETURN"),cancellable=true)
    private void anatomy(HumanoidArmorLayer original,LivingEntity wearer,ArmorItem item,ItemStack stack,EquipmentSlot slot,boolean debugging,CallbackInfoReturnable<AnimatedMesh> result){
        if(RenderContext.active() && Bones.nativeSkeleton(wearer))result.setReturnValue(ArmorMeshParts.get(result.getReturnValue(),Bones.patch(wearer).getArmature()));
    }
}
