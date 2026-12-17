package com.tom.tradeoptimizer.fabric.client;

import com.tom.tradeoptimizer.client.platform.IClientNetwork;
import com.tom.tradeoptimizer.network.ModPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

/** Fabric implementation of the client-send seam, discovered via META-INF/services. */
public final class FabricClientNetwork implements IClientNetwork {

    @Override
    public void sendToServer(ModPacket payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        payload.write(buf);
        ClientPlayNetworking.send(payload.id(), buf);
    }
}
