package dev.bloodysever;

import net.minecraft.world.entity.*;

public final class BodySupport {
    public static double drop(LivingEntity e){
        int mask=Wounds.mask(e);
        if(Bones.nativeSkeleton(e)){
            int legs=Limb.LEFT_LEG.bit()|Limb.RIGHT_LEG.bit();
            return (mask&legs)==legs?.75*(e.isBaby()?.5:1):0;
        }
        if(!FallbackAnatomy.supports(e))return 0;
        int supports=FallbackAnatomy.supportMask(e);
        if((mask&supports)!=supports)return 0;
        if(e.level.isClientSide && Wounds.data(e).contains("VisualDrop"))return Wounds.data(e).getDouble("VisualDrop");
        return FallbackAnatomy.supportHeight(e);
    }
    public static void resize(net.minecraftforge.event.entity.EntityEvent.Size event){
        if(!(event.getEntity() instanceof LivingEntity e))return;
        double drop=drop(e);if(drop<=0)return;
        var original=event.getNewSize();
        event.setNewSize(EntityDimensions.scalable(original.width,(float)Math.max(.25,original.height-drop)),false);
        event.setNewEyeHeight((float)Math.max(.1,event.getNewEyeHeight()-drop));
    }
    public static CutGeometry.Frame cut(LivingEntity e,Limb l,float partial,boolean detached){
        return Bones.nativeSkeleton(e)?Bones.worldFrame(Bones.patch(e),l,partial,detached):FallbackAnatomy.frame(e,l,detached);
    }
}

