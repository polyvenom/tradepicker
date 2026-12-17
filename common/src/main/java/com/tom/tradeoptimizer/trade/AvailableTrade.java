package com.tom.tradeoptimizer.trade;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * One trade option as shown in the picker grid: its identifying key + a preview
 * MerchantOffer at min cost so the client can display "what you'd give -> what
 * you'd get" without needing the registry on the client side.
 */
public record AvailableTrade(TradeKey key, MerchantOffer previewOffer) {

    public void write(FriendlyByteBuf buf) {
        key.write(buf);
        writeOffer(buf, previewOffer);
    }

    public static AvailableTrade read(FriendlyByteBuf buf) {
        return new AvailableTrade(TradeKey.read(buf), readOffer(buf));
    }

    /**
     * 1.20.1 has no MerchantOffer stream codec; this mirrors the per-offer body of
     * MerchantOffers.writeToStream / createFromStream.
     */
    private static void writeOffer(FriendlyByteBuf buf, MerchantOffer o) {
        buf.writeItem(o.getBaseCostA());
        buf.writeItem(o.getResult());
        buf.writeItem(o.getCostB());
        buf.writeBoolean(o.isOutOfStock());
        buf.writeInt(o.getUses());
        buf.writeInt(o.getMaxUses());
        buf.writeInt(o.getXp());
        buf.writeInt(o.getSpecialPriceDiff());
        buf.writeFloat(o.getPriceMultiplier());
        buf.writeInt(o.getDemand());
    }

    private static MerchantOffer readOffer(FriendlyByteBuf buf) {
        ItemStack costA = buf.readItem();
        ItemStack result = buf.readItem();
        ItemStack costB = buf.readItem();
        boolean outOfStock = buf.readBoolean();
        int uses = buf.readInt();
        int maxUses = buf.readInt();
        int xp = buf.readInt();
        int specialPrice = buf.readInt();
        float priceMultiplier = buf.readFloat();
        int demand = buf.readInt();
        MerchantOffer o = new MerchantOffer(costA, costB, result, uses, maxUses, xp, priceMultiplier, demand);
        if (outOfStock) o.setToOutOfStock();
        o.setSpecialPriceDiff(specialPrice);
        return o;
    }
}
