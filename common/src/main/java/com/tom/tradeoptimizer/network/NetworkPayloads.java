package com.tom.tradeoptimizer.network;

import com.tom.tradeoptimizer.TradeOptimizer;
import net.minecraft.resources.ResourceLocation;

/**
 * The payload channel ids, shared by every loader. Registration happens per loader in that
 * loader's networking implementation.
 */
public final class NetworkPayloads {
    private NetworkPayloads() {}

    // 1.20.1: no ResourceLocation.fromNamespaceAndPath (1.21+); the constructor is public.
    private static ResourceLocation id(String path) {
        return new ResourceLocation(TradeOptimizer.MOD_ID, path);
    }

    public static final ResourceLocation OPEN_PICKER = id("open_picker");

    public static final ResourceLocation PICKER_SUBMIT = id("picker_submit");

    public static final ResourceLocation RESET_VILLAGER = id("reset_villager");
}
