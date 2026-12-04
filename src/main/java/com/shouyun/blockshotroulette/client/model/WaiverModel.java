package com.shouyun.blockshotroulette.client.model;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.entity.WaiverEntity;

/**
 * Dynamically composites the player's 40x14 handwritten red-ink signature directly onto
 * the exact signature UV box x=[12,52), y=[39,53) of the 128x128 waiver.png texture in real time!
 */
public class WaiverModel extends GeoModel<WaiverEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/waiver.geo.json");
    private static final ResourceLocation BASE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/waiver.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/waiver.animation.json");

    private static final int SIG_OFFSET_X = 12;
    private static final int SIG_OFFSET_Y = 39;
    // ABGR packed crimson blood-ink (#9E161C)
    private static final int INK_ABGR = 0xFF1C169E;

    private String lastSignatureHex = "";
    private ResourceLocation dynamicTextureLoc = null;
    private DynamicTexture dynamicTexture = null;

    @Override
    public ResourceLocation getModelResource(WaiverEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(WaiverEntity animatable) {
        String hex = animatable.getEffectiveSignatureHex();
        if (hex == null || hex.isEmpty()) {
            return BASE_TEXTURE;
        }
        if (hex.equals(lastSignatureHex) && dynamicTextureLoc != null) {
            return dynamicTextureLoc;
        }
        ResourceLocation built = rebuildSignedTexture(hex);
        if (built != null) {
            lastSignatureHex = hex;
            return built;
        }
        return BASE_TEXTURE;
    }

    private ResourceLocation rebuildSignedTexture(String hex) {
        Minecraft mc = Minecraft.getInstance();
        Optional<Resource> res = mc.getResourceManager().getResource(BASE_TEXTURE);
        if (res.isEmpty()) {
            return null;
        }
        try (InputStream in = res.get().open()) {
            NativeImage image = NativeImage.read(in);
            int totalBits = WaiverEntity.SIG_WIDTH * WaiverEntity.SIG_HEIGHT;
            for (int bitIndex = 0; bitIndex < totalBits; bitIndex++) {
                int hexIdx = bitIndex / 4;
                if (hexIdx >= hex.length()) {
                    break;
                }
                int nibble = Character.digit(hex.charAt(hexIdx), 16);
                if (nibble < 0) {
                    continue;
                }
                boolean set = ((nibble >> (3 - (bitIndex % 4))) & 1) != 0;
                if (set) {
                    int sx = bitIndex % WaiverEntity.SIG_WIDTH;
                    int sy = bitIndex / WaiverEntity.SIG_WIDTH;
                    int px = SIG_OFFSET_X + sx;
                    int py = SIG_OFFSET_Y + sy;
                    if (px >= 0 && px < image.getWidth() && py >= 0 && py < image.getHeight()) {
                        image.setPixelRGBA(px, py, INK_ABGR);
                    }
                }
            }
            if (dynamicTexture != null) {
                dynamicTexture.setPixels(image);
                dynamicTexture.upload();
            } else {
                dynamicTexture = new DynamicTexture(image);
                dynamicTextureLoc = mc.getTextureManager().register("waiver_signed", dynamicTexture);
            }
            return dynamicTextureLoc;
        } catch (IOException e) {
            BlockshotRoulette.LOGGER.warn("Failed to composite signed waiver texture", e);
            return null;
        }
    }

    @Override
    public ResourceLocation getAnimationResource(WaiverEntity animatable) {
        return ANIMATION;
    }
}
