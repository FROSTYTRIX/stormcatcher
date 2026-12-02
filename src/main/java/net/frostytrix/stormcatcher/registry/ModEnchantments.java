package net.frostytrix.stormcatcher.registry;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Keys of the data-driven enchantments in {@code data/stormcatcher/enchantment/}. Arcing, Thunderous and Stormborn work
 * entirely from their JSON; Conductivity, Grounded, Capacitance and Recall are also read by code through {@link #level}.
 */
public final class ModEnchantments {
    /** Weapons: hits may leave the target Static Charged. */
    public static final ResourceKey<Enchantment> ARCING = key("arcing");
    /** Chestplate: lightning is absorbed into your Leyden Jars instead of hurting you. */
    public static final ResourceKey<Enchantment> CONDUCTIVITY = key("conductivity");
    /** Boots: immune to Static Charge, and static damage is reduced. */
    public static final ResourceKey<Enchantment> GROUNDED = key("grounded");
    /** Stormcaller Hammer and Leyden Jar: more storm charge capacity. */
    public static final ResourceKey<Enchantment> CAPACITANCE = key("capacitance");
    /** Mace: smash attacks under a rainy sky call lightning; the wielder is immune to it. */
    public static final ResourceKey<Enchantment> THUNDEROUS = key("thunderous");
    /** Trident: Channeling that already works in plain rain. */
    public static final ResourceKey<Enchantment> STORMBORN = key("stormborn");

    /** Stormcaller Hammer and Tempest Maul: a held press throws the weapon, which strikes with lightning and flies back. */
    public static final ResourceKey<Enchantment> RECALL = key("recall");

    private ModEnchantments() {
    }

    /** Level of {@code enchantment} on {@code stack}, or 0. Works without registry access, so it is safe anywhere. */
    public static int level(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : stack.getTagEnchantments().entrySet()) {
            if (entry.getKey().is(enchantment)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    private static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, Stormcatcher.id(name));
    }
}
