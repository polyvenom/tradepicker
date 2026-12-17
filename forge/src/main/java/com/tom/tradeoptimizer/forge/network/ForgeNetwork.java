package com.tom.tradeoptimizer.forge.network;

import com.tom.tradeoptimizer.TradeOptimizer;
import com.tom.tradeoptimizer.forge.client.ForgeClientHandlers;
import com.tom.tradeoptimizer.network.OpenPickerS2C;
import com.tom.tradeoptimizer.network.PickerSubmitC2S;
import com.tom.tradeoptimizer.network.ResetVillagerC2S;
import com.tom.tradeoptimizer.platform.INetwork;
import com.tom.tradeoptimizer.villager.ProfileController;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Forge networking: one SimpleChannel carrying the three payloads, plus the server-send seam.
 *
 * Both version predicates accept anything, including an absent channel, so a client without the
 * mod can still join (and the mod's client can join a server without it); canSendOpenPicker
 * then suppresses the picker for that player. OpenPickerS2C fits the 1 MiB clientbound cap.
 *
 * consumerMainThread runs each handler on the main thread and marks the packet handled.
 */
public final class ForgeNetwork implements INetwork {

    private static final String PROTOCOL = "1";

    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TradeOptimizer.MOD_ID, "main"),
            () -> PROTOCOL, v -> true, v -> true);

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(OpenPickerS2C.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenPickerS2C::write)
                .decoder(OpenPickerS2C::read)
                // The client-only body is in ForgeClientHandlers, never classloaded on a dedicated server.
                .consumerMainThread((payload, ctx) -> ForgeClientHandlers.openPicker(payload))
                .add();
        CHANNEL.messageBuilder(PickerSubmitC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PickerSubmitC2S::write)
                .decoder(PickerSubmitC2S::read)
                .consumerMainThread((payload, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) {
                        ProfileController.onPickerSubmit(player, payload.villagerId(), payload.level(), payload.picks());
                    }
                })
                .add();
        CHANNEL.messageBuilder(ResetVillagerC2S.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ResetVillagerC2S::write)
                .decoder(ResetVillagerC2S::read)
                .consumerMainThread((payload, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) ProfileController.onReset(player, payload.villagerId());
                })
                .add();
    }

    /** Client send; SimpleChannel dispatches on the message's class. */
    public static void sendToServer(Object payload) {
        CHANNEL.sendToServer(payload);
    }

    @Override
    public boolean canSendOpenPicker(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    @Override
    public void sendOpenPicker(ServerPlayer player, OpenPickerS2C payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }
}
