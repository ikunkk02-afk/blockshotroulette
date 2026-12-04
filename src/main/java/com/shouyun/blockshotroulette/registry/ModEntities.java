package com.shouyun.blockshotroulette.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.entity.DragonDealerEntity;
import com.shouyun.blockshotroulette.entity.SeatEntity;
import com.shouyun.blockshotroulette.entity.ShotgunEntity;
import com.shouyun.blockshotroulette.entity.ShotgunShellEntity;
import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.entity.WaiverEntity;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, BlockshotRoulette.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT = ENTITIES.register(
            "seat",
            () -> EntityType.Builder.of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("seat")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<ShotgunEntity>> SHOTGUN = ENTITIES.register(
            "shotgun",
            () -> EntityType.Builder.of(ShotgunEntity::new, MobCategory.MISC)
                    .sized(0.55f, 0.42f)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("shotgun")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<ShotgunShellEntity>> SHOTGUN_SHELL = ENTITIES.register(
            "shotgun_shell",
            () -> EntityType.Builder.of(ShotgunShellEntity::new, MobCategory.MISC)
                    .sized(0.22f, 0.22f)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("shotgun_shell")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<WaiverEntity>> WAIVER = ENTITIES.register(
            "waiver",
            () -> EntityType.Builder.of(WaiverEntity::new, MobCategory.MISC)
                    .sized(0.65f, 0.12f)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("waiver")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<TablePropEntity>> TABLE_PROP = ENTITIES.register(
            "table_prop",
            () -> EntityType.Builder.of(TablePropEntity::new, MobCategory.MISC)
                    .sized(0.32f, 0.36f)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("table_prop")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<DragonDealerEntity>> DRAGON_DEALER = ENTITIES.register(
            "dragon_dealer",
            () -> EntityType.Builder.of(DragonDealerEntity::new, MobCategory.MISC)
                    .sized(1.4f, 1.4f)
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("dragon_dealer")
    );

    private ModEntities() {}
}
