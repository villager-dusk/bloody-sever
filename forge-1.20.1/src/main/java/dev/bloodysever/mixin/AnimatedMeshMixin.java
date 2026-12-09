package dev.bloodysever.mixin;

import dev.bloodysever.client.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import yesman.epicfight.api.client.model.*;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AnimatedMesh.class,remap=false)
public abstract class AnimatedMeshMixin {
    @Inject(method="draw(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;IFFFFILyesman/epicfight/api/model/Armature;[Lyesman/epicfight/api/utils/math/OpenMatrix4f;)V",at=@At("HEAD"),cancellable=true)
    private void drawSlice(PoseStack stack,MultiBufferSource buffers,RenderType type,int light,float r,float g,float b,float a,int overlay,Armature armature,OpenMatrix4f[] poses,CallbackInfo ci){
        if(SliceRenderer.handles()){SliceRenderer.draw((AnimatedMesh)(Object)this,stack,buffers,type,light,r,g,b,a,overlay,armature,poses);ci.cancel();}else RenderContext.before((AnimatedMesh)(Object)this);
    }
    @Inject(method="drawToBuffer",at=@At("HEAD"),cancellable=true)
    private void bufferSlice(PoseStack stack,VertexConsumer out,Mesh.DrawingFunction drawing,int light,float r,float g,float b,float a,int overlay,Armature armature,OpenMatrix4f[] poses,CallbackInfo ci){
        if(SliceRenderer.handles()){SliceRenderer.draw((AnimatedMesh)(Object)this,stack,out,light,r,g,b,a,overlay,armature,poses);ci.cancel();}else RenderContext.before((AnimatedMesh)(Object)this);
    }
    @Inject(method={"draw(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/RenderType;IFFFFILyesman/epicfight/api/model/Armature;[Lyesman/epicfight/api/utils/math/OpenMatrix4f;)V","drawToBuffer"},at=@At("RETURN"))
    private void restore(CallbackInfo ci){if(!SliceRenderer.handles())RenderContext.after();}
}
