package dev.bloodysever.mixin;
import com.cravencraft.bloodybits.entity.BloodSprayEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
/** Some player subclasses omit "Player" from toString; their encode ID is still null. */
@Mixin(value=BloodSprayEntity.class,remap=false)
public abstract class BloodOwnerMixin {
    @Redirect(method={"setOwner","m_5602_"},at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;getEncodeId()Ljava/lang/String;"),require=0)
    private String ownerId(Entity e){return e instanceof net.minecraft.world.entity.player.Player?"player":net.minecraft.world.entity.EntityType.getKey(e.getType()).toString();}
    @Redirect(method={"setOwner","m_5602_"},at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;m_20078_()Ljava/lang/String;"),require=0)
    private String ownerIdSrg(Entity e){return ownerId(e);}
}
