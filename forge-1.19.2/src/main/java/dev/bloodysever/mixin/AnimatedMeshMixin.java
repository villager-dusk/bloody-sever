package dev.bloodysever.mixin;

import dev.bloodysever.client.RenderContext;
import yesman.epicfight.api.client.model.AnimatedMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AnimatedMesh.class,remap=false)
public abstract class AnimatedMeshMixin {
    @Inject(method="drawModelWithPose",at=@At("HEAD"))
    private void hide(CallbackInfo ci){RenderContext.before((AnimatedMesh)(Object)this);}
    @Inject(method="drawModelWithPose",at=@At("RETURN"))
    private void restore(CallbackInfo ci){RenderContext.after();}
}

