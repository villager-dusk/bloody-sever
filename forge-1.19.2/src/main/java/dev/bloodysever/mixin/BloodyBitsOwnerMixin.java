package dev.bloodysever.mixin;

import com.cravencraft.bloodybits.entity.custom.BloodSprayEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=BloodSprayEntity.class,remap=false)
public abstract class BloodyBitsOwnerMixin {
    @Redirect(method={"setOwner","m_5602_"},at=@At(value="FIELD",target="Lcom/cravencraft/bloodybits/entity/custom/BloodSprayEntity;ownerName:Ljava/lang/String;",opcode=181))
    private void normalizePlayerKey(BloodSprayEntity spray,String key){spray.ownerName=key==null?"player":key;}
}
