package net.frostytrix.stormcatcher.registry;

import java.util.EnumMap;
import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Stormcatcher.MOD_ID);

    /**
     * Charged copper wired with fulgurite: about as protective as chainmail, repaired with Charged Copper Ingots. Its
     * worn texture is {@code textures/models/armor/conductor_layer_1/2.png}.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CONDUCTOR = ARMOR_MATERIALS.register("conductor",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 2);
                        defense.put(ArmorItem.Type.LEGGINGS, 5);
                        defense.put(ArmorItem.Type.CHESTPLATE, 6);
                        defense.put(ArmorItem.Type.HELMET, 2);
                        defense.put(ArmorItem.Type.BODY, 5);
                    }),
                    12,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(ModItems.CHARGED_COPPER_INGOT.get()),
                    List.of(new ArmorMaterial.Layer(Stormcatcher.id("conductor"))),
                    0.0F,
                    0.0F));

    /**
     * Wool-lined boots soled with phantom membrane: barely armour at all, but grounded (see
     * {@code ConductiveStrikes#isGrounded}). Worn texture {@code textures/models/armor/grounding_layer_1.png}.
     */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GROUNDING = ARMOR_MATERIALS.register("grounding",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 1);
                        defense.put(ArmorItem.Type.LEGGINGS, 1);
                        defense.put(ArmorItem.Type.CHESTPLATE, 1);
                        defense.put(ArmorItem.Type.HELMET, 1);
                        defense.put(ArmorItem.Type.BODY, 1);
                    }),
                    15,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(Items.PHANTOM_MEMBRANE),
                    List.of(new ArmorMaterial.Layer(Stormcatcher.id("grounding"))),
                    0.0F,
                    0.0F));

    /** Iron boots with magnetite soles, as tough as iron. Worn texture {@code textures/models/armor/magnet_layer_1.png}. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MAGNET = ARMOR_MATERIALS.register("magnet",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        defense.put(ArmorItem.Type.BOOTS, 2);
                        defense.put(ArmorItem.Type.LEGGINGS, 5);
                        defense.put(ArmorItem.Type.CHESTPLATE, 6);
                        defense.put(ArmorItem.Type.HELMET, 2);
                        defense.put(ArmorItem.Type.BODY, 5);
                    }),
                    9,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(ModItems.MAGNETITE.get()),
                    List.of(new ArmorMaterial.Layer(Stormcatcher.id("magnet"))),
                    0.0F,
                    0.0F));

    private ModArmorMaterials() {
    }
}
