package com.tom.tradeoptimizer.fabric.platform;

import com.tom.tradeoptimizer.network.NetworkPayloads;
import com.tom.tradeoptimizer.network.OpenPickerS2C;
import com.tom.tradeoptimizer.platform.INetwork;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric implementation of the server-send seam. Vanilla's 1 MiB clientbound payload cap
 * comfortably fits the librarian's full option list (~30 KB).
 */
public final class FabricNetwork implements INetwork {

    @Override
    public boolean canSendOpenPicker(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, NetworkPayloads.OPEN_PICKER);
    }

    @Override
    public void sendOpenPicker(ServerPlayer player, OpenPickerS2C payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.write(buf);
        ServerPlayNetworking.send(player, payload.id(), buf);
    }
}
