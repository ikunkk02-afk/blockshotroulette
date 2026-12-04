package com.shouyun.blockshotroulette.game;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RodBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import com.shouyun.blockshotroulette.block.DevilDoorBlock;
import com.shouyun.blockshotroulette.block.DevilDoorBlockEntity;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.registry.ModBlocks;

/**
 * Builds an authentic 3-zone Buckshot Roulette underground venue in-world:
 * 1. Zone 1A (South, Z=18..22): Grimy tiled underground restroom (mirror, sink, pill counter, flickering copper bulb)
 * 2. Zone 1B (Z=14..17): Oxidized copper-grate catwalk & iron railings overlooking a 4-block-deep sunken underground
 *    nightclub rave pit (pulsing neon glass dancefloor & speaker stacks) leading straight to the Devil Door (7,1,13)
 * 3. Zone 2 (Center, Z=4..12): Chiaroscuro backroom gambling arena with sub-floor cable grates, caged overhead spotlight,
 *    East high-voltage medical defibrillator station, and West vintage CRT/electronics rack
 * 4. Zone 3 (North, Z=-3..3): Fathomless pitch-black concrete abyss behind the Dealer so live shots blast the Dealer
 *    straight into pure darkness!
 */
public final class RouletteRoomBuilder {
    public static final BlockPos OFFSET_DOOR = new BlockPos(7, 1, 13);
    public static final BlockPos OFFSET_TABLE = new BlockPos(7, 1, 7);
    public static final BlockPos OFFSET_LAMP = new BlockPos(7, 6, 7);
    public static final BlockPos OFFSET_SPAWN = new BlockPos(7, 1, 20);

    private RouletteRoomBuilder() {}

    public static BlockPos buildRoom(ServerLevel level, BlockPos origin) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState deepslateTiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState crackedTiles = Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
        BlockState deepslateBricks = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState crackedBricks = Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        BlockState tuffBricks = Blocks.TUFF_BRICKS.defaultBlockState();
        BlockState chiseledTuff = Blocks.CHISELED_TUFF.defaultBlockState();
        BlockState chiseledTuffBricks = Blocks.CHISELED_TUFF_BRICKS.defaultBlockState();
        BlockState polishedTuff = Blocks.POLISHED_TUFF.defaultBlockState();
        BlockState blackstone = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState blackstoneBricks = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState chiseledBlackstone = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        BlockState blackConcrete = Blocks.BLACK_CONCRETE.defaultBlockState();

        BlockState basaltY = Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        BlockState basaltX = Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState basaltZ = Blocks.POLISHED_BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

        BlockState oxidizedCopper = Blocks.WAXED_OXIDIZED_CUT_COPPER.defaultBlockState();
        BlockState weatheredCopper = Blocks.WAXED_WEATHERED_CUT_COPPER.defaultBlockState();
        BlockState copperGrate = Blocks.WAXED_OXIDIZED_COPPER_GRATE.defaultBlockState();
        BlockState weatheredGrate = Blocks.WAXED_WEATHERED_COPPER_GRATE.defaultBlockState();
        BlockState litCopperBulb = Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, true);
        BlockState dimOxidizedBulb = Blocks.WAXED_EXPOSED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, true);

        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState chainY = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
        BlockState chainX = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X);
        BlockState chainZ = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Z);
        BlockState warmLantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState soulLantern = Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

        BlockState light9 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 9);
        BlockState light12 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12);
        BlockState light13 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13);
        BlockState light14 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14);
        BlockState light15 = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);

        // =========================================================================
        // 0. Outer Structural Shell (X=0..14, Y=-4..8, Z=-3..22)
        // =========================================================================
        fill(level, origin, 0, -4, -3, 14, 8, 22, deepslateBricks);
        fill(level, origin, 1, 1, -2, 13, 7, 12, air);

        // =========================================================================
        // 1. Zone 3 (North, Z=-3..3): The Dealer's Pitch-Black Abyss!
        //    Pure black_concrete void with zero light blocks so the Dealer emerges
        //    from darkness and flies into pure shadow when blasted by a live round!
        // =========================================================================
        fill(level, origin, 0, 0, -3, 14, 8, 3, blackConcrete);
        fill(level, origin, 2, 1, -2, 12, 6, 3, air);
        // Heavy industrial threshold frame at Z=3 separating table chamber from the dark void
        fill(level, origin, 1, 1, 3, 2, 7, 3, basaltY);
        fill(level, origin, 12, 1, 3, 13, 7, 3, basaltY);
        fill(level, origin, 3, 6, 3, 11, 7, 3, blackstoneBricks);
        fill(level, origin, 3, 5, 3, 11, 5, 3, oxidizedCopper);
        // Hanging industrial chains flanking the abyss opening (leave center X=4..10 completely clear for knockback!)
        fill(level, origin, 3, 1, 2, 3, 4, 2, chainY);
        fill(level, origin, 11, 1, 2, 11, 4, 2, chainY);
        set(level, origin, 3, 4, 4, warmLantern);
        set(level, origin, 11, 4, 4, warmLantern);
        fill(level, origin, 3, 5, 4, 3, 7, 4, chainY);
        fill(level, origin, 11, 5, 4, 11, 7, 4, chainY);

        // =========================================================================
        // 2. Zone 2 (Center, Z=4..12): Backroom Gambling Arena & Sub-Floor Grates
        // =========================================================================
        // Sub-floor cable pit (Y=-1) under oxidized copper grates
        fill(level, origin, 1, 0, 4, 13, 0, 12, deepslateTiles);
        fill(level, origin, 3, -1, 5, 11, -1, 10, blackConcrete);
        fill(level, origin, 4, 0, 5, 10, 0, 9, copperGrate);
        // Sub-floor dim industrial glow bulbs & cable runs visible through grates
        set(level, origin, 5, -1, 6, dimOxidizedBulb);
        set(level, origin, 9, -1, 6, dimOxidizedBulb);
        set(level, origin, 5, -1, 8, dimOxidizedBulb);
        set(level, origin, 9, -1, 8, dimOxidizedBulb);
        fill(level, origin, 6, -1, 5, 8, -1, 9, basaltZ);

        // Solid anchored steel pads directly under wide 8-slot Table (4..10,0,5..9), South Seat (7,0,10), and North Dealer (7,0,5)
        fill(level, origin, 4, 0, 5, 10, 0, 9, blackstone);
        set(level, origin, 7, 0, 7, chiseledBlackstone);
        set(level, origin, 7, 0, 10, chiseledBlackstone);
        set(level, origin, 7, 0, 5, chiseledBlackstone);
        // Perimeter industrial floor curb around the grate pit
        fill(level, origin, 3, 0, 4, 11, 0, 4, chiseledTuffBricks);
        fill(level, origin, 3, 0, 10, 11, 0, 10, chiseledTuffBricks);
        fill(level, origin, 3, 0, 5, 3, 0, 9, chiseledTuffBricks);
        fill(level, origin, 11, 0, 5, 11, 0, 9, chiseledTuffBricks);

        // Chamber perimeter walls (gritty weathered industrial ribs, pipes, and vents)
        fill(level, origin, 0, 1, 4, 0, 7, 12, tuffBricks);
        fill(level, origin, 14, 1, 4, 14, 7, 12, tuffBricks);
        for (int rz : new int[] { 4, 7, 10, 12 }) {
            fill(level, origin, 1, 1, rz, 1, 7, rz, basaltY);
            fill(level, origin, 13, 1, rz, 13, 7, rz, basaltY);
        }
        fill(level, origin, 1, 6, 4, 1, 7, 12, blackstoneBricks);
        fill(level, origin, 13, 6, 4, 13, 7, 12, blackstoneBricks);
        fill(level, origin, 1, 8, 4, 13, 8, 12, deepslateTiles);

        // Overhead industrial I-beam ceiling trusses & cable trays
        for (int bz : new int[] { 5, 9, 11 }) {
            fill(level, origin, 2, 7, bz, 12, 7, bz, basaltX);
        }
        fill(level, origin, 1, 7, 7, 3, 7, 7, basaltX);
        fill(level, origin, 11, 7, 7, 13, 7, 7, basaltX);
        fill(level, origin, 4, 7, 7, 6, 7, 7, chainX);
        fill(level, origin, 8, 7, 7, 10, 7, 7, chainX);

        // Central Caged Overhead Spotlight directly above the Roulette Table (7, 6, 7)
        set(level, origin, 7, 7, 7, Blocks.REDSTONE_BLOCK.defaultBlockState());
        set(level, origin, 6, 6, 7, trapdoor(Direction.EAST, Half.TOP, false));
        set(level, origin, 8, 6, 7, trapdoor(Direction.WEST, Half.TOP, false));
        set(level, origin, 7, 6, 6, trapdoor(Direction.SOUTH, Half.TOP, false));
        set(level, origin, 7, 6, 8, trapdoor(Direction.NORTH, Half.TOP, false));
        set(level, origin, 7, 6, 7, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));

        // 2A. East Side (X=11..13, Z=5..9): High-Voltage Medical Defibrillator & Capacitor Rig!
        fill(level, origin, 12, 1, 5, 12, 3, 9, chiseledTuff);
        set(level, origin, 12, 2, 6, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        set(level, origin, 12, 2, 8, Blocks.BLAST_FURNACE.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        set(level, origin, 12, 2, 7, litCopperBulb);
        set(level, origin, 12, 3, 7, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.WEST));
        // High-voltage copper defibrillator electrodes & cable feed toward the table!
        set(level, origin, 12, 4, 6, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(RodBlock.FACING, Direction.UP));
        set(level, origin, 12, 4, 8, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(RodBlock.FACING, Direction.UP));
        set(level, origin, 11, 1, 6, Blocks.ANVIL.defaultBlockState());
        set(level, origin, 11, 2, 6, dimOxidizedBulb);
        fill(level, origin, 10, 1, 7, 11, 1, 7, chainX);

        // 2B. West Side (X=1..3, Z=5..9): Vintage CRT Electronics Rack, Oscilloscope & Vents!
        fill(level, origin, 2, 1, 5, 2, 3, 9, chiseledTuff);
        set(level, origin, 2, 2, 6, Blocks.CRAFTER.defaultBlockState());
        set(level, origin, 2, 2, 8, Blocks.SMOKER.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        set(level, origin, 2, 2, 7, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.EAST));
        set(level, origin, 2, 3, 7, Blocks.LODESTONE.defaultBlockState());
        fill(level, origin, 2, 4, 6, 2, 5, 8, ironBars);
        fill(level, origin, 3, 1, 7, 4, 1, 7, chainX);

        // =========================================================================
        // 3. Bulkhead Wall & Devil Doorway at Z=13
        // =========================================================================
        fill(level, origin, 1, 1, 13, 13, 7, 13, blackstoneBricks);
        fill(level, origin, 5, 1, 13, 5, 4, 13, basaltY);
        fill(level, origin, 9, 1, 13, 9, 4, 13, basaltY);
        fill(level, origin, 5, 4, 13, 9, 4, 13, weatheredCopper);
        fill(level, origin, 6, 0, 13, 8, 0, 13, weatheredCopper);
        fill(level, origin, 6, 1, 13, 8, 3, 13, air);

        // =========================================================================
        // 4. Zone 1B (Z=14..17): Oxidized Grate Catwalk & Sunken Underground Nightclub Pit!
        // =========================================================================
        // Carve open upper hall + twin 4-block-deep nightclub shafts on Left (X=1..4) and Right (X=10..13)
        fill(level, origin, 1, -3, 14, 13, 6, 17, air);
        fill(level, origin, 1, 7, 14, 13, 7, 17, deepslateTiles);

        // Central industrial catwalk bridge (X=5..9, Y=0, Z=14..17)
        fill(level, origin, 5, -3, 14, 9, -1, 17, air);
        fill(level, origin, 5, 0, 14, 5, 0, 17, blackstoneBricks);
        fill(level, origin, 9, 0, 14, 9, 0, 17, blackstoneBricks);
        fill(level, origin, 6, 0, 14, 8, 0, 17, weatheredGrate);
        set(level, origin, 7, 0, 15, blackstone);
        set(level, origin, 7, 0, 16, blackstone);
        // Waist-high industrial iron railings overlooking the sunken nightclub abyss on BOTH sides!
        fill(level, origin, 5, 1, 14, 5, 2, 17, ironBars);
        fill(level, origin, 9, 1, 14, 9, 2, 17, ironBars);
        // Catwalk support pillars plunging into the pit
        fill(level, origin, 5, -3, 14, 5, -1, 14, basaltY);
        fill(level, origin, 9, -3, 14, 9, -1, 14, basaltY);
        fill(level, origin, 5, -3, 17, 5, -1, 17, basaltY);
        fill(level, origin, 9, -3, 17, 9, -1, 17, basaltY);

        // Sunken Underground Nightclub Rave Floor (Y=-4 neon strobes under Y=-3 stained glass!)
        for (int x = 1; x <= 13; x++) {
            for (int z = 14; z <= 17; z++) {
                boolean checker = ((x + z) % 2 == 0);
                set(level, origin, x, -4, z, checker
                        ? Blocks.SEA_LANTERN.defaultBlockState()
                        : Blocks.BLACK_CONCRETE.defaultBlockState());
                BlockState neonGlass = ((x + z) % 3 == 0)
                        ? Blocks.MAGENTA_STAINED_GLASS.defaultBlockState()
                        : (((x + z) % 2 == 0)
                                ? Blocks.CYAN_STAINED_GLASS.defaultBlockState()
                                : Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
                set(level, origin, x, -3, z, neonGlass);
            }
        }
        // Club subwoofer speaker stacks & hanging industrial chains in the abyss
        for (int sx : new int[] { 1, 13 }) {
            fill(level, origin, sx, -2, 15, sx, 1, 16, Blocks.NOTE_BLOCK.defaultBlockState());
            set(level, origin, sx, 2, 15, Blocks.OBSERVER.defaultBlockState()
                    .setValue(ObserverBlock.FACING, sx == 1 ? Direction.EAST : Direction.WEST));
            set(level, origin, sx, 2, 16, Blocks.OBSERVER.defaultBlockState()
                    .setValue(ObserverBlock.FACING, sx == 1 ? Direction.EAST : Direction.WEST));
        }
        for (int cx : new int[] { 3, 11 }) {
            fill(level, origin, cx, 2, 15, cx, 6, 15, chainY);
            set(level, origin, cx, 1, 15, soulLantern);
        }

        // =========================================================================
        // 5. Zone 1A (South, Z=18..22): Grimy Tiled Underground Restroom (Spawn!)
        // =========================================================================
        fill(level, origin, 3, 0, 18, 11, 5, 22, tuffBricks);
        fill(level, origin, 4, 1, 18, 10, 4, 21, air);
        // Open gritty doorway from Restroom onto the Nightclub Catwalk (X=6..8, Y=1..3, Z=18)
        fill(level, origin, 5, 1, 18, 9, 4, 18, blackstoneBricks);
        fill(level, origin, 6, 0, 18, 8, 0, 18, chiseledTuffBricks);
        fill(level, origin, 6, 1, 18, 8, 3, 18, air);

        // Checkered worn bathroom tile floor (Y=0, X=4..10, Z=19..21)
        for (int x = 4; x <= 10; x++) {
            for (int z = 19; z <= 21; z++) {
                BlockState tile = ((x + z) % 2 == 0)
                        ? Blocks.CALCITE.defaultBlockState()
                        : ((x == 6 && z == 20) ? crackedTiles : Blocks.POLISHED_DIORITE.defaultBlockState());
                set(level, origin, x, 0, z, tile);
            }
        }
        // Dirty quartz-brick lower tiled wainscot & stained upper walls
        fill(level, origin, 3, 1, 19, 3, 2, 21, Blocks.QUARTZ_BRICKS.defaultBlockState());
        fill(level, origin, 11, 1, 19, 11, 2, 21, Blocks.QUARTZ_BRICKS.defaultBlockState());
        fill(level, origin, 4, 1, 22, 10, 2, 22, Blocks.QUARTZ_BRICKS.defaultBlockState());
        fill(level, origin, 3, 3, 19, 3, 4, 21, polishedTuff);
        fill(level, origin, 11, 3, 19, 11, 4, 21, polishedTuff);
        fill(level, origin, 4, 3, 22, 10, 4, 22, crackedBricks);

        // East Restroom Sink, Faucet & Stained Mirror (X=10, Z=19..21)
        BlockState topSlab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        set(level, origin, 10, 1, 19, topSlab);
        set(level, origin, 10, 1, 20, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        set(level, origin, 10, 1, 21, topSlab);
        set(level, origin, 10, 2, 20, Blocks.TRIPWIRE_HOOK.defaultBlockState()
                .setValue(TripWireHookBlock.FACING, Direction.WEST));
        fill(level, origin, 11, 2, 19, 11, 3, 21, Blocks.TINTED_GLASS.defaultBlockState());

        // West Restroom Pill Counter & Flickering Old Monitor (X=4, Z=19..21)
        set(level, origin, 4, 1, 19, topSlab);
        set(level, origin, 4, 1, 20, topSlab);
        set(level, origin, 4, 2, 19, Blocks.BREWING_STAND.defaultBlockState());
        set(level, origin, 4, 2, 20, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.EAST));

        // Overhead Restroom Industrial Copper Bulb & crisp bathroom lighting
        set(level, origin, 7, 4, 20, litCopperBulb);
        set(level, origin, 7, 3, 20, light14);
        set(level, origin, 5, 3, 19, light12);
        set(level, origin, 9, 3, 19, light12);
        set(level, origin, 5, 3, 21, light12);
        set(level, origin, 9, 3, 21, light12);

        // =========================================================================
        // 6. Balanced Industrial Lighting (Bright clear tabletop & props, readable walls, dark North void!)
        // =========================================================================
        // Outer arena soft fill first, then crisp max-brightness spotlight pool directly over table & 3D waiver
        fill(level, origin, 5, 3, 5, 9, 3, 9, light14);
        fill(level, origin, 6, 2, 6, 8, 3, 8, light15);
        // Catch the Dealer's face & shoulders cleanly at the edge of the abyss
        set(level, origin, 7, 2, 5, light14);
        set(level, origin, 7, 3, 5, light14);
        set(level, origin, 5, 4, 3, light9);
        set(level, origin, 9, 4, 3, light9);
        // Clear industrial rim lighting on East Defibrillator & West CRT racks + upper ceiling trusses
        set(level, origin, 11, 3, 5, light12);
        set(level, origin, 11, 3, 7, light13);
        set(level, origin, 11, 3, 9, light12);
        set(level, origin, 3, 3, 5, light12);
        set(level, origin, 3, 3, 7, light13);
        set(level, origin, 3, 3, 9, light12);
        set(level, origin, 4, 5, 7, light12);
        set(level, origin, 10, 5, 7, light12);
        // South arena, Devil Doorway (both sides), and Catwalk illumination
        set(level, origin, 5, 3, 11, light13);
        set(level, origin, 7, 3, 11, light13);
        set(level, origin, 9, 3, 11, light13);
        set(level, origin, 7, 2, 12, light13);
        set(level, origin, 7, 3, 12, light13);
        set(level, origin, 7, 2, 14, light13);
        set(level, origin, 7, 3, 14, light14);
        set(level, origin, 7, 3, 16, light13);
        set(level, origin, 3, 3, 15, light12);
        set(level, origin, 11, 3, 15, light12);

        // =========================================================================
        // 7. Place Linked Devil Door & 2-Player Roulette Table
        // =========================================================================
        BlockPos doorPos = origin.offset(OFFSET_DOOR);
        BlockPos tablePos = origin.offset(OFFSET_TABLE);
        BlockPos lampPos = origin.offset(OFFSET_LAMP);

        level.setBlock(doorPos, ModBlocks.DEVIL_DOOR.get().defaultBlockState()
                .setValue(DevilDoorBlock.FACING, Direction.NORTH)
                .setValue(DevilDoorBlock.OPEN, false), Block.UPDATE_ALL);
        level.setBlock(tablePos, ModBlocks.ROULETTE_TABLE.get().defaultBlockState(), Block.UPDATE_ALL);

        if (level.getBlockEntity(doorPos) instanceof DevilDoorBlockEntity doorBe) {
            doorBe.setLinkedTablePos(tablePos);
        }
        if (level.getBlockEntity(tablePos) instanceof RouletteTableBlockEntity tableBe) {
            tableBe.setLinkedRoomAnchors(doorPos, lampPos);
        }

        // Refresh iron bars connections
        updateBars(level, origin, 5, 1, 14, 9, 2, 17);
        updateBars(level, origin, 2, 4, 6, 2, 5, 8);

        return tablePos;
    }

    private static BlockState trapdoor(Direction facing, Half half, boolean open) {
        return Blocks.IRON_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, facing)
                .setValue(TrapDoorBlock.HALF, half)
                .setValue(TrapDoorBlock.OPEN, open)
                .setValue(TrapDoorBlock.POWERED, false);
    }

    private static void fill(ServerLevel level, BlockPos origin, int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    level.setBlock(origin.offset(x, y, z), state, Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    private static void set(ServerLevel level, BlockPos origin, int x, int y, int z, BlockState state) {
        level.setBlock(origin.offset(x, y, z), state, Block.UPDATE_ALL);
    }

    private static void updateBars(ServerLevel level, BlockPos origin, int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    BlockPos p = origin.offset(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (s.getBlock() instanceof IronBarsBlock) {
                        level.updateNeighborsAt(p, s.getBlock());
                    }
                }
            }
        }
    }
}
