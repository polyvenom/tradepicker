package com.tom.tradeoptimizer.network;

import com.tom.tradeoptimizer.trade.TradeKey;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Client -> server: the player picked these trades for the indicated villager+level.
 * The server validates picks against the real trade pool before applying
 * (see ProfileController.onPickerSubmit).
 */
public record PickerSubmitC2S(UUID villagerId, int level, List<TradeKey> picks) implements ModPacket {

    /**
     * Hard cap on the pick count read off the wire, so a crafted packet can't force a huge
     * ArrayList pre-allocation.
     */
    private static final int MAX_PICKS = 64;

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(villagerId);
        buf.writeVarInt(level);
        buf.writeVarInt(picks.size());
        for (TradeKey k : picks) k.write(buf);
    }

    public static PickerSubmitC2S read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        int level = buf.readVarInt();
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_PICKS) {
            throw new DecoderException("PickerSubmitC2S pick count out of range: " + n);
        }
        List<TradeKey> picks = new ArrayList<>(n);
        for (int i = 0; i < n; i++) picks.add(TradeKey.read(buf));
        return new PickerSubmitC2S(id, level, picks);
    }

    @Override
    public ResourceLocation id() {
        return NetworkPayloads.PICKER_SUBMIT;
    }
}
