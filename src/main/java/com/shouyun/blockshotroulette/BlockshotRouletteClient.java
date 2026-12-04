package com.shouyun.blockshotroulette;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

import com.shouyun.blockshotroulette.client.ClientBgmController;
import com.shouyun.blockshotroulette.client.ClientCameraController;
import com.shouyun.blockshotroulette.client.ClientTableController;
import com.shouyun.blockshotroulette.client.RouletteHudOverlay;
import com.shouyun.blockshotroulette.client.renderer.DevilDoorRenderer;
import com.shouyun.blockshotroulette.client.renderer.DragonDealerRenderer;
import com.shouyun.blockshotroulette.client.renderer.RouletteTableRenderer;
import com.shouyun.blockshotroulette.client.renderer.SeatRenderer;
import com.shouyun.blockshotroulette.client.renderer.ShotgunRenderer;
import com.shouyun.blockshotroulette.client.renderer.ShotgunShellRenderer;
import com.shouyun.blockshotroulette.client.renderer.TablePropRenderer;
import com.shouyun.blockshotroulette.client.renderer.WaiverRenderer;
import com.shouyun.blockshotroulette.registry.ModBlockEntities;
import com.shouyun.blockshotroulette.registry.ModEntities;

@Mod(value = BlockshotRoulette.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = BlockshotRoulette.MODID, value = Dist.CLIENT)
public class BlockshotRouletteClient {
    public static final KeyMapping QUICK_CHALLENGE_KEY = new KeyMapping(
            "key.blockshotroulette.quick_challenge",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F7,
            "key.categories.blockshotroulette"
    );

    public BlockshotRouletteClient(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        NeoForge.EVENT_BUS.addListener(ClientCameraController::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClientCameraController::onComputeCameraAngles);
        // HIGH priority so external Zoom/Magnifier mods (Just Zoom, WI Zoom, Zoomify, OK Zoomer, Zume) apply cleanly on top!
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ClientCameraController::onComputeFov);
        NeoForge.EVENT_BUS.addListener(ClientCameraController::onRenderHand);
        NeoForge.EVENT_BUS.addListener(RouletteHudOverlay::onRenderVanillaLayer);
        NeoForge.EVENT_BUS.addListener(ClientTableController::onClientTick);
        NeoForge.EVENT_BUS.addListener(ClientTableController::onInteractionClick);
        NeoForge.EVENT_BUS.addListener(ClientBgmController::onClientTick);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DEVIL_DOOR.get(), DevilDoorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ROULETTE_TABLE.get(), RouletteTableRenderer::new);

        event.registerEntityRenderer(ModEntities.SEAT.get(), SeatRenderer::new);
        event.registerEntityRenderer(ModEntities.SHOTGUN.get(), ShotgunRenderer::new);
        event.registerEntityRenderer(ModEntities.SHOTGUN_SHELL.get(), ShotgunShellRenderer::new);
        event.registerEntityRenderer(ModEntities.WAIVER.get(), WaiverRenderer::new);
        event.registerEntityRenderer(ModEntities.TABLE_PROP.get(), TablePropRenderer::new);
        event.registerEntityRenderer(ModEntities.DRAGON_DEALER.get(), DragonDealerRenderer::new);
    }

    @SubscribeEvent
    static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "roulette_hud"),
                RouletteHudOverlay::render);
    }

    @SubscribeEvent
    static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(QUICK_CHALLENGE_KEY);
    }
}
