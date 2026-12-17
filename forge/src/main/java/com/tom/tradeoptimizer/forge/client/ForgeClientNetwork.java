package com.tom.tradeoptimizer.forge.client;

import com.tom.tradeoptimizer.client.platform.IClientNetwork;
import com.tom.tradeoptimizer.forge.network.ForgeNetwork;
import com.tom.tradeoptimizer.network.ModPacket;

/** Forge implementation of the client-send seam, discovered via META-INF/services. */
public final class ForgeClientNetwork implements IClientNetwork {

    @Override
    public void sendToServer(ModPacket payload) {
        ForgeNetwork.sendToServer(payload);
    }
}
