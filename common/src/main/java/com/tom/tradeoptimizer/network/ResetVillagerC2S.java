package com.tom.tradeoptimizer.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Client -> server: reset this villager — clear all picks, drop XP/level back to Novice, and
 * wipe its offers. The server replies with a chat message and does not auto-open the picker.
 */
public record ResetVillagerC2S(UUID villagerId) implements ModPacket {

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(villagerId);
    }

    public static ResetVillagerC2S read(FriendlyByteBuf buf) {
        return new ResetVillagerC2S(buf.readUUID());
    }

    @Override
    public ResourceLocation id() {
        return NetworkPayloads.RESET_VILLAGER;
    }
}
