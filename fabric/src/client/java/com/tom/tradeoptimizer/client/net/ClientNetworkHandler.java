package com.tom.tradeoptimizer.client.net;

import com.tom.tradeoptimizer.client.ui.TradePickerScreen;
import com.tom.tradeoptimizer.network.NetworkPayloads;
import com.tom.tradeoptimizer.network.OpenPickerS2C;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientNetworkHandler {
    private ClientNetworkHandler() {}

    public static void register() {
        // Decoded on the network thread (1.20.1 Fabric), opened on the client thread.
        ClientPlayNetworking.registerGlobalReceiver(NetworkPayloads.OPEN_PICKER, (client, handler, buf, sender) -> {
            OpenPickerS2C payload = OpenPickerS2C.read(buf);
            client.execute(() -> client.setScreen(new TradePickerScreen(payload)));
        });
    }
}
