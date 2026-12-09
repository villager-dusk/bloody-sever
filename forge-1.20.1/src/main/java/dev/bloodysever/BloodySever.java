package dev.bloodysever;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import net.minecraft.world.entity.*;

@Mod(BloodySever.ID)
public class BloodySever {
    public static final String ID = "bloodysever";
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final RegistryObject<EntityType<SeveredLimb>> LIMB = ENTITIES.register("severed_limb",
        () -> EntityType.Builder.<SeveredLimb>of(SeveredLimb::new, MobCategory.MISC)
            .sized(0.3F, 0.3F).clientTrackingRange(12).updateInterval(2).build(ID + ":severed_limb"));
    public BloodySever() {
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SeverConfig.SPEC);
        Network.init();
        MinecraftForge.EVENT_BUS.register(SeverEvents.class);
        MinecraftForge.EVENT_BUS.register(Corpses.class);
    }
}
