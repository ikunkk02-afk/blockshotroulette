package com.shouyun.blockshotroulette.client.model;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.game.RouletteItemType;

/**
 * Resolves GeckoLib geo/animation/texture for all 8 tabletop items,
 * gracefully falling back to item_spyglass if any optional asset pack hasn't been copied in yet.
 */
public class TablePropModel extends GeoModel<TablePropEntity> {
    private final Map<RouletteItemType, Boolean> assetExistsCache = new EnumMap<>(RouletteItemType.class);

    private RouletteItemType resolveEffectiveType(TablePropEntity entity) {
        RouletteItemType requested = entity.getItemType();
        if (requested.hasBundledFallback()) {
            return requested;
        }
        Boolean cached = assetExistsCache.get(requested);
        if (cached == null) {
            var rm = Minecraft.getInstance().getResourceManager();
            cached = rm.getResource(requested.geoLocation()).isPresent()
                    && rm.getResource(requested.animationLocation()).isPresent()
                    && rm.getResource(requested.textureLocation()).isPresent();
            assetExistsCache.put(requested, cached);
        }
        return cached ? requested : RouletteItemType.SPYGLASS;
    }

    public void clearCache() {
        assetExistsCache.clear();
    }

    @Override
    public ResourceLocation getModelResource(TablePropEntity animatable) {
        return resolveEffectiveType(animatable).geoLocation();
    }

    @Override
    public ResourceLocation getTextureResource(TablePropEntity animatable) {
        return resolveEffectiveType(animatable).textureLocation();
    }

    @Override
    public ResourceLocation getAnimationResource(TablePropEntity animatable) {
        return resolveEffectiveType(animatable).animationLocation();
    }
}
