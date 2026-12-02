package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven damage types ({@code data/stormcatcher/damage_type/*.json}). Two keys, mirroring vanilla's
 * magic/indirectMagic split, so each gets a death message with the right number of arguments.
 */
public final class ModDamageTypes {
    /** Environmental shock with no attacker: Static Charge shorting out in water or rain. */
    public static final ResourceKey<DamageType> STATIC_SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE, Stormcatcher.id("static_shock"));
    /** A lightning arc thrown by someone: hammer chains, overloads and Storm Wisp bolts. */
    public static final ResourceKey<DamageType> STATIC_ARC = ResourceKey.create(Registries.DAMAGE_TYPE, Stormcatcher.id("static_arc"));
    /** Supercell hail, or a hailstone thrown by someone. */
    public static final ResourceKey<DamageType> HAIL = ResourceKey.create(Registries.DAMAGE_TYPE, Stormcatcher.id("hail"));

    public static DamageSource staticShock(Level level) {
        return level.damageSources().source(STATIC_SHOCK);
    }

    public static DamageSource staticArc(Level level, @Nullable Entity directEntity, @Nullable Entity causingEntity) {
        return level.damageSources().source(STATIC_ARC, causingEntity, directEntity);
    }

    public static DamageSource hail(Level level, @Nullable Entity directEntity, @Nullable Entity causingEntity) {
        return level.damageSources().source(HAIL, directEntity, causingEntity);
    }

    private ModDamageTypes() {
    }
}
