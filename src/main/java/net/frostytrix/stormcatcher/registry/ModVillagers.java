package net.frostytrix.stormcatcher.registry;

import com.google.common.collect.ImmutableSet;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Meteorologist works at a Storm Barometer. Its trades live in {@link net.frostytrix.stormcatcher.event.VillagerEvents};
 * its outfit in {@code textures/entity/villager/profession/meteorologist.png} (and the zombie_villager equivalent).
 */
public final class ModVillagers {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, Stormcatcher.MOD_ID);

    public static final DeferredHolder<VillagerProfession, VillagerProfession> METEOROLOGIST = PROFESSIONS.register("meteorologist",
            () -> new VillagerProfession("meteorologist",
                    poi -> poi.is(ModPoiTypes.METEOROLOGIST.getKey()),
                    poi -> poi.is(ModPoiTypes.METEOROLOGIST.getKey()),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_CARTOGRAPHER));

    private ModVillagers() {
    }
}
