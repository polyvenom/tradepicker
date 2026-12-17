package com.tom.tradeoptimizer.network;

import com.tom.tradeoptimizer.villager.ProfileController;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ServerNetworkHandler {
    private ServerNetworkHandler() {}

    public static void register() {
        // 1.20.1 Fabric receivers run on the network thread: decode there, then hand off to the
        // server thread. server.execute joins the same task queue vanilla's own packets (e.g.
        // entity interact) are scheduled on, so arrival order is preserved.
        ServerPlayNetworking.registerGlobalReceiver(NetworkPayloads.PICKER_SUBMIT, (server, player, handler, buf, sender) -> {
            PickerSubmitC2S payload = PickerSubmitC2S.read(buf);
            server.execute(() -> ProfileController.onPickerSubmit(player,
                    payload.villagerId(), payload.level(), payload.picks()));
        });

        ServerPlayNetworking.registerGlobalReceiver(NetworkPayloads.RESET_VILLAGER, (server, player, handler, buf, sender) -> {
            ResetVillagerC2S payload = ResetVillagerC2S.read(buf);
            server.execute(() -> ProfileController.onReset(player, payload.villagerId()));
        });
    }
}
