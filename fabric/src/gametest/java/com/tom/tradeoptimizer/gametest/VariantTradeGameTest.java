package com.tom.tradeoptimizer.gametest;

import com.tom.tradeoptimizer.trade.AvailableTrade;
import com.tom.tradeoptimizer.trade.OfferFactory;
import com.tom.tradeoptimizer.trade.TradeKey;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * #14: random-variant trades. Dyed leather rolls its dye from the RandomSource, so it expands
 * into one card per dye colour, and each card must regenerate to exactly what it shows.
 * Suspicious stew needs no expansion: vanilla lists one fixed-effect listing per effect
 * (SuspiciousStewForEmerald), and the test locks that.
 *
 * Farmer and leatherworker are untouched by trade_rebalance (always on in game tests).
 */
public class VariantTradeGameTest {

    private static Villager villager(GameTestHelper helper, VillagerProfession prof, int lvl) {
        var registries = helper.getLevel().registryAccess();
        Villager v = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        v.setVillagerData(v.getVillagerData()
                .setType(VillagerType.PLAINS)
                .setProfession(prof)
                .setLevel(lvl));
        return v;
    }

    // 1.20.1: no data components; stew effects are the Effects NBT list (EffectId + EffectDuration).
    private static List<Tag> stewEffects(ItemStack stew) {
        CompoundTag tag = stew.getTag();
        if (tag == null) return List.of();
        ListTag list = tag.getList("Effects", Tag.TAG_COMPOUND);
        return List.copyOf(list);
    }

    @GameTest(template = "fabric-gametest-api-v1:empty")
    public void stewIsOneCardPerEffect(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager v = villager(helper, VillagerProfession.FARMER, 4);

        int stewCards = 0;
        Set<Object> distinct = new HashSet<>();
        for (AvailableTrade t : OfferFactory.enumerate(level, v, 4)) {
            TradeKey k = t.key();
            ItemStack result = t.previewOffer().getResult();
            if (!result.is(Items.SUSPICIOUS_STEW)) continue;
            stewCards++;
            helper.assertTrue(stewEffects(result).size() == 1, k.id() + ": card should show exactly one effect");
            distinct.add(stewEffects(result).get(0));

            Optional<MerchantOffer> o = OfferFactory.generate(level, v, k, 4);
            helper.assertTrue(o.isPresent(), "generate should regenerate " + k.id());
            helper.assertTrue(stewEffects(o.get().getResult()).equals(stewEffects(result)),
                    k.id() + ": regenerated stew effect differs from the card");
            helper.assertTrue(o.get().getBaseCostA().getCount() == t.previewOffer().getBaseCostA().getCount(),
                    k.id() + ": regenerated cost differs from the card");
        }
        helper.assertTrue(distinct.size() == stewCards, "stew cards must all carry distinct effects");
        helper.assertTrue(stewCards == 6, "vanilla stew has 6 effects, got " + stewCards);
        helper.succeed();
    }

    @GameTest(template = "fabric-gametest-api-v1:empty")
    public void dyedLeatherExpandsIntoOneCardPerColour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager v = villager(helper, VillagerProfession.LEATHERWORKER, 1);

        Map<String, Set<Integer>> coloursPerItem = new HashMap<>();
        for (AvailableTrade t : OfferFactory.enumerate(level, v, 1)) {
            TradeKey k = t.key();
            ItemStack result = t.previewOffer().getResult();
            if (!(result.getItem() instanceof DyeableLeatherItem dyed && dyed.hasCustomColor(result))) continue;
            helper.assertTrue(OfferFactory.isDyeKey(k), "dyed card should carry a dye key: " + k.id());
            coloursPerItem.computeIfAbsent(result.getItem().toString(), x -> new HashSet<>())
                    .add(dyed.getColor(result));

            Optional<MerchantOffer> o = OfferFactory.generate(level, v, k, 1);
            helper.assertTrue(o.isPresent(), "generate should regenerate " + k.id());
            helper.assertTrue(ItemStack.matches(o.get().getResult(), result),
                    k.id() + ": regenerated item differs from the card");
            helper.assertTrue(o.get().getBaseCostA().getCount() == t.previewOffer().getBaseCostA().getCount(),
                    k.id() + ": regenerated cost differs from the card");
        }
        helper.assertTrue(!coloursPerItem.isEmpty(), "leatherworker level 1 should offer dyed leather");
        for (var e : coloursPerItem.entrySet()) {
            helper.assertTrue(e.getValue().size() == 16,
                    e.getKey() + ": expected 16 distinct colours, got " + e.getValue().size());
        }
        helper.succeed();
    }
}
