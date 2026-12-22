package net.frostytrix.stormcatcher.item;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * The random storm traits a Storm Anvil forges into gear. An item is forged once: the trait is stored in
 * {@code stormcatcher:thunderforged} and its attribute bonus is added to the item's own modifiers.
 */
public final class ThunderforgedTraits {
    /** What kind of gear a trait suits. */
    public enum Kind { WEAPON, ARMOR, TOOL }

    public enum Trait {
        /** Weapons: +2 attack damage. */
        CHARGED("charged", Kind.WEAPON, Attributes.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_VALUE),
        /** Weapons: +0.4 attack speed. */
        SWIFT("swift", Kind.WEAPON, Attributes.ATTACK_SPEED, 0.4, AttributeModifier.Operation.ADD_VALUE),
        /** Armour: +1 armour toughness. */
        INSULATED("insulated", Kind.ARMOR, Attributes.ARMOR_TOUGHNESS, 1.0, AttributeModifier.Operation.ADD_VALUE),
        /** Armour: +5% movement speed. */
        FLEET("fleet", Kind.ARMOR, Attributes.MOVEMENT_SPEED, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        /** Tools: +25% mining speed. */
        GALVANIC("galvanic", Kind.TOOL, Attributes.BLOCK_BREAK_SPEED, 0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
        /** Tools: +1 block of reach. */
        LONG_ARC("long_arc", Kind.TOOL, Attributes.BLOCK_INTERACTION_RANGE, 1.0, AttributeModifier.Operation.ADD_VALUE);

        private final String id;
        private final Kind kind;
        private final Holder<Attribute> attribute;
        private final double amount;
        private final AttributeModifier.Operation operation;

        Trait(String id, Kind kind, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
            this.id = id;
            this.kind = kind;
            this.attribute = attribute;
            this.amount = amount;
            this.operation = operation;
        }

        public String id() {
            return id;
        }

        public Component displayName() {
            return Component.translatable("thunderforged.stormcatcher." + id);
        }

        public static Optional<Trait> byId(String id) {
            return Arrays.stream(values()).filter(trait -> trait.id.equals(id)).findFirst();
        }
    }

    private ThunderforgedTraits() {
    }

    public static Optional<Kind> kindOf(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem) {
            return Optional.of(Kind.ARMOR);
        }
        if (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.getItem() instanceof StormcallerHammerItem
                || stack.getItem() instanceof MaceItem || stack.getItem() instanceof TridentItem) {
            return Optional.of(Kind.WEAPON);
        }
        if (stack.getItem() instanceof DiggerItem) {
            return Optional.of(Kind.TOOL);
        }
        return Optional.empty();
    }

    public static boolean isForged(ItemStack stack) {
        return stack.has(ModDataComponents.THUNDERFORGED.get());
    }

    /** Forges a random fitting trait into {@code stack}. Empty if it isn't gear or was already forged. */
    public static Optional<Trait> forge(ItemStack stack, RandomSource random) {
        if (isForged(stack)) {
            return Optional.empty();
        }
        Optional<Kind> kind = kindOf(stack);
        if (kind.isEmpty()) {
            return Optional.empty();
        }
        List<Trait> candidates = Arrays.stream(Trait.values()).filter(trait -> trait.kind == kind.get()).toList();
        Trait trait = candidates.get(random.nextInt(candidates.size()));
        apply(stack, trait);
        return Optional.of(trait);
    }

    /**
     * Adds {@code trait}'s modifier on top of the item's own (its component, or the item's defaults for armour, whose
     * modifiers aren't stored in a component), so nothing it already had is lost. The modifier is named after the slot too:
     * two worn pieces with the same trait would otherwise replace each other's bonus instead of adding up.
     */
    public static void apply(ItemStack stack, Trait trait) {
        ItemAttributeModifiers base = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (base.modifiers().isEmpty()) {
            base = stack.getItem().getDefaultAttributeModifiers(stack);
        }
        EquipmentSlotGroup slots = stack.getItem() instanceof ArmorItem armor
                ? EquipmentSlotGroup.bySlot(armor.getEquipmentSlot()) : EquipmentSlotGroup.MAINHAND;
        AttributeModifier modifier = new AttributeModifier(Stormcatcher.id("thunderforged_" + trait.id + "." + slots.getSerializedName()),
                trait.amount, trait.operation);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, base.withModifierAdded(trait.attribute, modifier, slots));
        stack.set(ModDataComponents.THUNDERFORGED.get(), trait.id);
    }
}
