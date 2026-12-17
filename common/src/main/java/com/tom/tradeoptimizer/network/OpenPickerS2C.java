package com.tom.tradeoptimizer.network;

import com.tom.tradeoptimizer.trade.AvailableTrade;
import com.tom.tradeoptimizer.trade.TradeKey;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server -> client: open the trade picker for this villager at this level.
 *
 *  villagerId       — the entity UUID to remember on the client side
 *  profession       — display string ("FARMER", "LIBRARIAN", etc.)
 *  level            — the merchant level being picked (1-5)
 *  picksRequired    — how many trades the player must select (vanilla = 2)
 *  maxBookPicks     — how many of those picks may be enchanted books. Equals picksRequired when
 *                     vanillaBookLimits is off (no effective limit); when on it's vanilla's
 *                     per-level book-trade count (usually 1), so the rest must be non-book trades.
 *  available        — every possible trade for (profession, level) with min-cost preview
 *  ownedKeys        — keys within {@code available} that this villager already sells (earlier
 *                     picks or legacy offers); the client marks those cards (#7). Empty when the
 *                     server already filtered them out (hidePickedTrades on).
 */
public record OpenPickerS2C(
        UUID villagerId,
        String profession,
        int level,
        int picksRequired,
        int maxBookPicks,
        List<AvailableTrade> available,
        List<TradeKey> ownedKeys
) implements ModPacket {

    /**
     * Upper bound on trade previews read off the wire (a librarian's pool is ~100-200), so a
     * malicious server can't force a huge ArrayList pre-allocation on the client.
     */
    private static final int MAX_TRADES = 4096;

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(villagerId);
        buf.writeUtf(profession);
        buf.writeVarInt(level);
        buf.writeVarInt(picksRequired);
        buf.writeVarInt(maxBookPicks);
        buf.writeVarInt(available.size());
        for (AvailableTrade t : available) t.write(buf);
        buf.writeVarInt(ownedKeys.size());
        for (TradeKey k : ownedKeys) k.write(buf);
    }

    public static OpenPickerS2C read(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        String prof = buf.readUtf();
        int level = buf.readVarInt();
        int required = buf.readVarInt();
        int maxBookPicks = buf.readVarInt();
        int n = buf.readVarInt();
        if (n < 0 || n > MAX_TRADES) {
            throw new DecoderException("OpenPickerS2C trade count out of range: " + n);
        }
        List<AvailableTrade> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) list.add(AvailableTrade.read(buf));
        int owned = buf.readVarInt();
        if (owned < 0 || owned > MAX_TRADES) {
            throw new DecoderException("OpenPickerS2C owned-key count out of range: " + owned);
        }
        List<TradeKey> ownedKeys = new ArrayList<>(owned);
        for (int i = 0; i < owned; i++) ownedKeys.add(TradeKey.read(buf));
        return new OpenPickerS2C(id, prof, level, required, maxBookPicks, list, ownedKeys);
    }

    @Override
    public ResourceLocation id() {
        return NetworkPayloads.OPEN_PICKER;
    }
}
