package com.tom.tradeoptimizer.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * A payload the loaders can send. 1.20.1 predates CustomPacketPayload/StreamCodec, so each
 * record writes itself to a FriendlyByteBuf and exposes a static {@code read(FriendlyByteBuf)};
 * the loader module owns the channel plumbing.
 */
public interface ModPacket {
    /** The channel id (Fabric) / message name for this payload. */
    ResourceLocation id();

    void write(FriendlyByteBuf buf);
}
