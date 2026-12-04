package com.shouyun.blockshotroulette.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.item.BossContractItem;
import com.shouyun.blockshotroulette.item.RoomBuilderItem;
import com.shouyun.blockshotroulette.item.StimulantItem;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(BlockshotRoulette.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BlockshotRoulette.MODID);

    public static final DeferredItem<BlockItem> DEVIL_DOOR =
            ITEMS.registerSimpleBlockItem("devil_door", ModBlocks.DEVIL_DOOR);

    public static final DeferredItem<BlockItem> ROULETTE_TABLE =
            ITEMS.registerSimpleBlockItem("roulette_table", ModBlocks.ROULETTE_TABLE);

    public static final DeferredItem<RoomBuilderItem> ROOM_BUILDER =
            ITEMS.register("room_builder", () -> new RoomBuilderItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BossContractItem> BOSS_CONTRACT =
            ITEMS.register("boss_contract", () -> new BossContractItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<StimulantItem> STIMULANT =
            ITEMS.register("stimulant", () -> new StimulantItem(new Item.Properties().stacksTo(16)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_TABS.register(
            "main_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + BlockshotRoulette.MODID))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ROULETTE_TABLE.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ROOM_BUILDER.get());
                        output.accept(BOSS_CONTRACT.get());
                        output.accept(STIMULANT.get());
                        output.accept(ROULETTE_TABLE.get());
                        output.accept(DEVIL_DOOR.get());
                    })
                    .build()
    );

    private ModItems() {}
}
