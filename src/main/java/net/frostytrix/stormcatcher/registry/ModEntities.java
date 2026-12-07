package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ArcEel;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.frostytrix.stormcatcher.entity.ConductiveArrow;
import net.frostytrix.stormcatcher.entity.Glasscrab;
import net.frostytrix.stormcatcher.entity.Hailstone;
import net.frostytrix.stormcatcher.entity.Spark;
import net.frostytrix.stormcatcher.entity.StaticBolt;
import net.frostytrix.stormcatcher.entity.StaticMite;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.frostytrix.stormcatcher.entity.StormWisp;
import net.frostytrix.stormcatcher.entity.TempestElemental;
import net.frostytrix.stormcatcher.entity.ThrownBottledLightning;
import net.frostytrix.stormcatcher.entity.ThrownFulgurLance;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.frostytrix.stormcatcher.entity.ThunderCharge;
import net.frostytrix.stormcatcher.entity.Thunderhead;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Stormcatcher.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StormWisp>> STORM_WISP = register("storm_wisp",
            EntityType.Builder.<StormWisp>of(StormWisp::new, MobCategory.MONSTER)
                    .sized(0.75F, 0.75F)
                    .eyeHeight(0.375F)
                    .fireImmune()
                    .clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<Spark>> SPARK = register("spark",
            EntityType.Builder.<Spark>of(Spark::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.4F)
                    .eyeHeight(0.2F)
                    .fireImmune()
                    .clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<BallLightning>> BALL_LIGHTNING = register("ball_lightning",
            EntityType.Builder.<BallLightning>of(BallLightning::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.6F)
                    .eyeHeight(0.3F)
                    .fireImmune()
                    .clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<StaticBolt>> STATIC_BOLT = register("static_bolt",
            EntityType.Builder.<StaticBolt>of(StaticBolt::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .clientTrackingRange(4)
                    .updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownBottledLightning>> BOTTLED_LIGHTNING = register("bottled_lightning",
            EntityType.Builder.<ThrownBottledLightning>of(ThrownBottledLightning::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<StormKite>> STORM_KITE = register("storm_kite",
            EntityType.Builder.<StormKite>of(StormKite::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(10)
                    .updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<ArcWraith>> ARC_WRAITH = register("arc_wraith",
            EntityType.Builder.<ArcWraith>of(ArcWraith::new, MobCategory.MONSTER)
                    .sized(1.2F, 1.2F)
                    .eyeHeight(0.6F)
                    .fireImmune()
                    .clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<Thunderhead>> THUNDERHEAD = register("thunderhead",
            EntityType.Builder.<Thunderhead>of(Thunderhead::new, MobCategory.MONSTER)
                    .sized(1.5F, 1.2F)
                    .eyeHeight(0.7F)
                    .fireImmune()
                    .clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<StaticMite>> STATIC_MITE = register("static_mite",
            EntityType.Builder.<StaticMite>of(StaticMite::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.3F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(8));

    public static final DeferredHolder<EntityType<?>, EntityType<Glasscrab>> GLASSCRAB = register("glasscrab",
            EntityType.Builder.<Glasscrab>of(Glasscrab::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.45F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ArcEel>> ARC_EEL = register("arc_eel",
            EntityType.Builder.<ArcEel>of(ArcEel::new, MobCategory.WATER_AMBIENT)
                    .sized(0.7F, 0.4F)
                    .eyeHeight(0.26F)
                    .clientTrackingRange(4));

    public static final DeferredHolder<EntityType<?>, EntityType<ConductiveArrow>> CONDUCTIVE_ARROW = register("conductive_arrow",
            EntityType.Builder.<ConductiveArrow>of(ConductiveArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(4)
                    .updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<Hailstone>> HAILSTONE = register("hailstone",
            EntityType.Builder.<Hailstone>of(Hailstone::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .noSave()
                    .clientTrackingRange(4)
                    .updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ThunderCharge>> THUNDER_CHARGE = register("thunder_charge",
            EntityType.Builder.<ThunderCharge>of(ThunderCharge::new, MobCategory.MISC)
                    .sized(0.3125F, 0.3125F)
                    .eyeHeight(0.0F)
                    .clientTrackingRange(4)
                    .updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownFulgurLance>> FULGUR_LANCE = register("fulgur_lance",
            EntityType.Builder.<ThrownFulgurLance>of(ThrownFulgurLance::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.13F)
                    .fireImmune()
                    .clientTrackingRange(4)
                    .updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownStormHammer>> STORM_HAMMER = register("storm_hammer",
            EntityType.Builder.<ThrownStormHammer>of(ThrownStormHammer::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .fireImmune()
                    .clientTrackingRange(4)
                    .updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<TempestElemental>> TEMPEST_ELEMENTAL = register("tempest_elemental",
            EntityType.Builder.<TempestElemental>of(TempestElemental::new, MobCategory.MONSTER)
                    .sized(2.2F, 2.2F)
                    .eyeHeight(1.1F)
                    .fireImmune()
                    .clientTrackingRange(12));

    public static final DeferredHolder<EntityType<?>, EntityType<CloudWhale>> CLOUD_WHALE = register("cloud_whale",
            EntityType.Builder.<CloudWhale>of(CloudWhale::new, MobCategory.CREATURE)
                    .sized(4.5F, 3.5F)
                    .eyeHeight(2.0F)
                    .fireImmune()
                    .clientTrackingRange(16));

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String name, EntityType.Builder<T> builder) {
        return ENTITY_TYPES.register(name, () -> builder.build(Stormcatcher.id(name).toString()));
    }

    private ModEntities() {
    }
}
