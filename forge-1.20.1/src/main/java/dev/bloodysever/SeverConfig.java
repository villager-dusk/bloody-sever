package dev.bloodysever;

import net.minecraftforge.common.ForgeConfigSpec;

public final class SeverConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue CHANCE, DAMAGE, AIM_TOLERANCE;
    public static final ForgeConfigSpec.IntValue BLEED_TICKS, INTERVAL, LIMB_LIFETIME, MAX_BLOOD, BLOOD_MULTIPLIER, MAX_CUTS, MAX_CORPSE_CUTS;
    public static final ForgeConfigSpec.BooleanValue PLAYERS, REQUIRE_WEAPON, AIM_ASSIST, WEAPON_CUTS, PATCH_CORPSES, SCREEN_BLOOD, WATER_BLOOD, MULTI_CUTS, CUT_SOUND, CUT_SHAKE, CUT_HITSTOP, ENTITY_BLOOD;
    static {
        var b = new ForgeConfigSpec.Builder();
        CHANCE = b.comment("Chance per successful player melee hit; 1 = always.").defineInRange("severChance", 0.8, 0, 1);
        DAMAGE = b.comment("Health points per wound per bleeding pulse.").defineInRange("bleedDamage", 1.0, 0, 40);
        BLEED_TICKS = b.defineInRange("bleedDurationTicks", 1200, 20, 72000);
        INTERVAL = b.defineInRange("bleedDamageIntervalTicks", 20, 10, 1200);
        LIMB_LIFETIME = b.defineInRange("limbLifetimeTicks", 1800, 40, 72000);
        MAX_BLOOD = b.comment("Maximum additional active Bloody Bits sprays per dimension.").defineInRange("maxExtraBloodEntities", 480, 0, 2000);
        BLOOD_MULTIPLIER = b.comment("Blood volume multiplier; does not multiply bleeding damage.").defineInRange("bloodVolumeMultiplier", 3, 1, 10);
        MAX_CUTS = b.comment("Maximum successful trajectory cuts per anatomical region, including torso. One linked cut counts once for each affected region. Existing cuts are retained when lowered.").defineInRange("maxCutsPerLimb", 3, 1, 16);
        MAX_CORPSE_CUTS=b.comment("Maximum successful postmortem dismemberments per retained corpse; independent of living-limb limits. 0 disables corpse dismemberment. One multi-region operation counts once. Misses do not count.").defineInRange("maxCorpseCuts",8,0,64);
        PLAYERS = b.define("allowSeverPlayers", true);
        REQUIRE_WEAPON = b.comment("Require a held item (bare hands cannot sever).").define("requireHeldWeapon", true);
        AIM_ASSIST = b.comment("Prefer remaining limbs under the player's server-side eye/look ray. Fall back to weapon-bone distance if the ray misses all remaining limbs.").define("crosshairLimbPriority", true);
        AIM_TOLERANCE = b.comment("Extra aim allowance in blocks beyond the limb's approximate radius.").defineInRange("crosshairTolerance", 0.08, 0, 0.5);
        WEAPON_CUTS = b.comment("True: cut Epic Fight humanoid skin and armor along the animated weapon's sweep plane. Never fall back to whole-limb drops in this mode.","False: detach whole anatomical limbs. Only affects new cuts; existing wounds retain their saved shape.").define("weaponTrajectoryCuts",false);
        PATCH_CORPSES=b.comment("Preserve the frozen final body of entities with an Epic Fight patch, using limbLifetimeTicks from the time of death.").define("retainPatchedCorpses",true);
        SCREEN_BLOOD=b.comment("Nearby players receive directional, occlusion-checked blood spatters on their screen.").define("nearbyScreenBlood",true);
        WATER_BLOOD=b.comment("Blood entering water temporarily tints connected nearby water; does not replace blocks.").define("bloodInWater",true);
        MULTI_CUTS=b.comment("Trajectory cutting only: true cuts multiple body regions along one plane; false clips only the struck region. Existing fragments and cut histories are preserved.").define("simultaneousLimbCuts",true);
        CUT_SOUND=b.comment("Play a wet blade cutting sound after a successful live or corpse split.").define("cuttingSounds",true);
        CUT_SHAKE=b.comment("Short camera impulse after a successful live or corpse split.").define("cuttingScreenShake",true);
        CUT_HITSTOP=b.comment("Briefly slow the attack animation after an actual cut; never pauses the world.").define("cuttingHitStop",true);
        ENTITY_BLOOD=b.comment("Blood droplets leave attached surface stains on entities; water washes them away.").define("entityBloodStains",true);
        SPEC = b.build();
    }
}


