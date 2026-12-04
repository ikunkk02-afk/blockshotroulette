package com.shouyun.blockshotroulette.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Sound events matching every GeckoLib keyframe effect id in the mod animations.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, BlockshotRoulette.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> KICK_IMPACT = register("kick_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_SLAM = register("door_slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_LATCH = register("door_latch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HATCH_OPEN = register("hatch_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUN_PICKUP = register("gun_pickup");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOT_LIVE = register("shot_live");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOT_BLANK = register("shot_blank");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUMP_BACK = register("pump_back");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUMP_FORWARD = register("pump_forward");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_INSERT = register("shell_insert");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAPER_SLIDE = register("paper_slide");
    public static final DeferredHolder<SoundEvent, SoundEvent> WAIVER_STAMP = register("waiver_stamp");
    public static final DeferredHolder<SoundEvent, SoundEvent> ITEM_USE = register("item_use");

    public static final DeferredHolder<SoundEvent, SoundEvent> BGM_GENERAL_RELEASE = register("bgm_general_release");
    public static final DeferredHolder<SoundEvent, SoundEvent> BGM_BEFORE_EVERY_LOAD = register("bgm_before_every_load");
    public static final DeferredHolder<SoundEvent, SoundEvent> BGM_BEFORE_EVERY_LOAD_REMIX = register("bgm_before_every_load_remix");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static SoundEvent byKeyframeName(String name) {
        return switch (name) {
            case "kick_impact" -> KICK_IMPACT.get();
            case "door_slam" -> DOOR_SLAM.get();
            case "door_latch" -> DOOR_LATCH.get();
            case "hatch_open" -> HATCH_OPEN.get();
            case "gun_pickup" -> GUN_PICKUP.get();
            case "shot_live" -> SHOT_LIVE.get();
            case "shot_blank" -> SHOT_BLANK.get();
            case "pump_back" -> PUMP_BACK.get();
            case "pump_forward" -> PUMP_FORWARD.get();
            case "shell_insert" -> SHELL_INSERT.get();
            case "paper_slide" -> PAPER_SLIDE.get();
            case "waiver_stamp" -> WAIVER_STAMP.get();
            case "item_use" -> ITEM_USE.get();
            default -> null;
        };
    }
}
