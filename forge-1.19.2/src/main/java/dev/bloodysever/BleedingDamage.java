package dev.bloodysever;

import net.minecraft.world.damagesource.DamageSource;

public final class BleedingDamage extends DamageSource {
    public static final BleedingDamage INSTANCE=new BleedingDamage();
    private BleedingDamage(){super("bloodysever.bleeding");bypassArmor();}
}

