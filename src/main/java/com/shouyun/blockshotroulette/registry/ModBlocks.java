package com.shouyun.blockshotroulette.registry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.DevilDoorBlock;
import com.shouyun.blockshotroulette.block.RouletteTableBlock;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(BlockshotRoulette.MODID);

    public static final DeferredBlock<DevilDoorBlock> DEVIL_DOOR = BLOCKS.register(
            "devil_door",
            () -> new DevilDoorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 1200.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 8)
                    .noOcclusion())
    );

    public static final DeferredBlock<RouletteTableBlock> ROULETTE_TABLE = BLOCKS.register(
            "roulette_table",
            () -> new RouletteTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(5.0f, 1200.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 12)
                    .noOcclusion())
    );

    private ModBlocks() {}
}
