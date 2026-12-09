package dev.bloodysever;

import net.minecraftforge.common.ForgeConfigSpec;

public final class SeverConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue CHANCE, DAMAGE, AIM_TOLERANCE;
    public static final ForgeConfigSpec.IntValue BLEED_TICKS, INTERVAL, LIMB_LIFETIME, MAX_BLOOD, BLOOD_MULTIPLIER;
    public static final ForgeConfigSpec.BooleanValue PLAYERS, REQUIRE_WEAPON, AIM_ASSIST;
    static {
        var b = new ForgeConfigSpec.Builder();
        CHANCE = b.comment("Chance per successful player melee hit; 1 = always.").defineInRange("severChance", 0.8, 0, 1);
        DAMAGE = b.comment("Health points per wound per bleeding pulse.").defineInRange("bleedDamage", 1.0, 0, 40);
        BLEED_TICKS = b.defineInRange("bleedDurationTicks", 1200, 20, 72000);
        INTERVAL = b.defineInRange("bleedDamageIntervalTicks", 20, 10, 1200);
        LIMB_LIFETIME = b.defineInRange("limbLifetimeTicks", 1800, 40, 72000);
        MAX_BLOOD = b.comment("Maximum additional active Bloody Bits sprays per dimension.").defineInRange("maxExtraBloodEntities", 480, 0, 2000);
        BLOOD_MULTIPLIER = b.comment("Blood volume multiplier; does not multiply bleeding damage.").defineInRange("bloodVolumeMultiplier", 3, 1, 10);
        PLAYERS = b.define("allowSeverPlayers", true);
        REQUIRE_WEAPON = b.comment("Require a held item (bare hands cannot sever).").define("requireHeldWeapon", true);
        AIM_ASSIST = b.comment("Prefer remaining limbs under the player's server-side eye/look ray. Fall back to weapon-bone distance if the ray misses all remaining limbs.").define("crosshairLimbPriority", true);
        AIM_TOLERANCE = b.comment("Extra aim allowance in blocks beyond the limb's approximate radius.").defineInRange("crosshairTolerance", 0.08, 0, 0.5);
        SPEC = b.build();
    }
}


