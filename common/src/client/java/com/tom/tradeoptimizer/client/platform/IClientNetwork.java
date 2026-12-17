package com.tom.tradeoptimizer.client.platform;

import com.tom.tradeoptimizer.network.ModPacket;

/** Client→server send hook the shared picker UI needs (submit picks, reset villager). */
public interface IClientNetwork {
    void sendToServer(ModPacket payload);
}
