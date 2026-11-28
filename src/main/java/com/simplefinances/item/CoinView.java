package com.simplefinances.item;

import com.simplefinances.registry.ModComponents;
import com.simplefinances.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A uniform view over every coin that can be converted: the old admin-awarded
 * collectibles and the new biome coins. Used by the conversion logic, the
 * wallet screen and the server collection.
 */
public record CoinView(ItemStack icon, Component name, long value, String albumKey, CollectibleInfo info) {
    public static CoinView of(ItemStack stack) {
        if (stack.getItem() instanceof BiomeCoinItem coin) {
            return new CoinView(
                    stack.copyWithCount(1),
                    stack.getHoverName(),
                    coin.condition().conversionValue(),
                    albumKey(coin.biome(), coin.condition()),
                    null
            );
        }
        if (stack.getItem() instanceof CollectibleCoinItem coin) {
            CollectibleTier tier = coin.tier();
            return new CoinView(
                    new ItemStack(tier.item()),
                    tier.displayName(),
                    tier.conversionValue(),
                    tier.id(),
                    stack.get(ModComponents.COLLECTIBLE_INFO)
            );
        }
        return null;
    }

    public static CoinView fromAlbumKey(String key) {
        String safeKey = key == null ? "" : key;
        int split = safeKey.indexOf(':');
        if (split > 0) {
            CoinBiome biome = CoinBiome.byId(safeKey.substring(0, split));
            if (biome != null) {
                // Nether coins had a single "perfect" tier before the difficulty
                // split. Resolve old keys to their current fixed condition.
                CoinCondition condition = biome.nether()
                        ? biome.fixedCondition()
                        : CoinCondition.byId(safeKey.substring(split + 1));
                CoinView view = biomeView(biome, condition, safeKey);
                if (view != null) {
                    return view;
                }
            }
        } else {
            // Legacy Nether collection entries may have no condition suffix.
            CoinBiome biome = CoinBiome.byId(safeKey);
            if (biome != null && biome.nether()) {
                CoinView view = biomeView(biome, biome.fixedCondition(), safeKey);
                if (view != null) {
                    return view;
                }
            }
        }
        CollectibleTier tier = CollectibleTier.byId(safeKey);
        return new CoinView(new ItemStack(tier.item()), tier.displayName(), tier.conversionValue(), tier.id(), null);
    }

    private static CoinView biomeView(CoinBiome biome, CoinCondition condition, String key) {
        if (condition == null) {
            return null;
        }
        Item item = ModItems.coin(biome, condition);
        if (item == null) {
            return null;
        }
        ItemStack icon = new ItemStack(item);
        return new CoinView(icon, icon.getHoverName(), condition.conversionValue(), key, null);
    }

    public static String albumKey(CoinBiome biome, CoinCondition condition) {
        return biome.id() + ":" + condition.id();
    }
}
