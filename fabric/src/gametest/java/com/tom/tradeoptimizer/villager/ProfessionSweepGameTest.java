package com.tom.tradeoptimizer.villager;

import com.tom.tradeoptimizer.TradeOptimizer;
import com.tom.tradeoptimizer.gametest.MockPlayers;
import com.tom.tradeoptimizer.trade.AvailableTrade;
import com.tom.tradeoptimizer.trade.OfferFactory;
import com.tom.tradeoptimizer.trade.TradeKey;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Release sweep: every profession, villager biome and merchant level, driven through the game's
 * entry points, with every failure collected so one run reports them all.
 *
 * The other suites pin one mechanic on one profession (mostly farmer); this one keeps a change to
 * enumeration, generation, levelling or pricing from passing by breaking an untested profession.
 * It reads professions and biomes from the registries, so new ones are swept automatically.
 *
 * Game tests always run with trade_rebalance on (see OwnershipGateGameTest), so armorer and
 * librarian are swept against VillagerTrades.EXPERIMENTAL_TRADES rather than the default tables.
 */
public class ProfessionSweepGameTest {

    private static final int MAX_LEVEL = 5;
    private static final int MAX_REPORTED = 40;

    /**
     * Vanilla's thirteen trading professions. A sweep that finds fewer would pass with nothing checked.
     */
    private static final int MIN_PROFESSIONS = 13;

    /**
     * Every card the picker could show must generate into a real offer matching what the card
     * advertised (same items, same counts).
     */
    @GameTest(template = "fabric-gametest-api-v1:empty", timeoutTicks = 400)
    public void everyCardInEveryPoolGeneratesWhatItShows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        List<String> problems = new ArrayList<>();
        int cards = 0;

        for (VillagerProfession prof : tradingProfessions(level)) {
            for (VillagerType type : sorted(BuiltInRegistries.VILLAGER_TYPE)) {
                Villager villager = spawn(helper, prof, type, 1);
                try {
                    for (int lvl = 1; lvl <= MAX_LEVEL; lvl++) {
                        villager.setVillagerData(villager.getVillagerData().setLevel(lvl));
                        String where = name(prof) + "/" + name(type) + " L" + lvl;

                        if (OfferFactory.listingsFor(level, villager.getVillagerData().getProfession(), lvl) == null) {
                            problems.add(where + ": no trade listings");
                            continue;
                        }

                        List<AvailableTrade> available;
                        try {
                            available = OfferFactory.enumerate(level, villager, lvl);
                        } catch (Exception e) {
                            problems.add(where + ": enumerate threw " + e);
                            continue;
                        }
                        if (available.isEmpty()) { problems.add(where + ": empty pool"); continue; }

                        for (AvailableTrade card : available) {
                            cards++;
                            String at = where + " " + card.key().id();
                            Optional<MerchantOffer> generated;
                            try {
                                generated = OfferFactory.generate(level, villager, card.key(), lvl);
                            } catch (Exception e) {
                                problems.add(at + ": generate threw " + e);
                                continue;
                            }
                            if (generated.isEmpty()) { problems.add(at + ": generates nothing"); continue; }
                            String mismatch = describeMismatch(card.previewOffer(), generated.get());
                            if (mismatch != null) problems.add(at + ": card shows " + mismatch);
                        }
                    }
                } finally {
                    villager.discard();
                }
            }
        }

        int professions = tradingProfessions(level).size();
        if (professions < MIN_PROFESSIONS) problems.add("only " + professions + " trading professions found");
        report(helper, problems, professions + " professions, " + cards + " cards checked");
    }

    /**
     * Each profession taken Novice to Master through the real pick and level-up path, then cured,
     * with the vanilla discount formula checked on every offer it sells.
     *
     * Levels with a choice go through onPickerSubmit, the rest through sendPicker's auto-progress,
     * as in the game. Covers the held level-up, the grant on both paths, offer building, and that
     * a master villager can't be pushed past Master.
     */
    @GameTest(template = "fabric-gametest-api-v1:empty", timeoutTicks = 400)
    public void everyProfessionLevelsToMasterAndTakesTheCureDiscount(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = MockPlayers.near(helper);
        VillagerProfileState state = VillagerProfileState.get(level);
        List<String> problems = new ArrayList<>();
        int offersChecked = 0;

        for (VillagerProfession prof : tradingProfessions(level)) {
            Villager villager = spawn(helper, prof, VillagerType.PLAINS, 1);
            String who = name(prof);
            try {
                VillagerProfile profile = VillagerProfile.fresh(villager.getUUID(),
                        BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof).toString(), player.getUUID());
                state.update(profile);

                for (int lvl = 1; lvl <= MAX_LEVEL; lvl++) {
                    String where = who + " L" + lvl;
                    if (lvl > 1) {
                        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(lvl - 1));
                        if (!ProfileController.isDueToLevelUp(villager)) {
                            problems.add(where + ": not due after earning the XP for it");
                        }
                    }

                    // No-choice ranks auto-progress; the rest need a submit.
                    ProfileController.sendPicker(player, villager, profile, lvl);
                    profile = state.get(villager.getUUID());
                    if (!profile.isFilled(lvl)) {
                        List<AvailableTrade> available = OfferFactory.enumerate(level, villager, lvl);
                        List<TradeKey> picks = new ArrayList<>();
                        for (int i = 0; i < Math.min(2, available.size()); i++) {
                            picks.add(available.get(i).key());
                        }
                        ProfileController.onPickerSubmit(player, villager.getUUID(), lvl, picks);
                        profile = state.get(villager.getUUID());
                    }

                    if (villager.getVillagerData().getLevel() != lvl) {
                        problems.add(where + ": rank is " + villager.getVillagerData().getLevel()
                                + " after picking");
                    }
                    if (!profile.isFilled(lvl)) problems.add(where + ": picks not stored");

                    int expectedOffers = 0;
                    for (int l = 1; l <= lvl; l++) expectedOffers += profile.picksFor(l).size();
                    MerchantOffers offers = villager.getOffers();
                    int actual = offers == null ? 0 : offers.size();
                    if (actual != expectedOffers) {
                        problems.add(where + ": " + actual + " offers for " + expectedOffers + " picks");
                    }
                }

                villager.setVillagerXp(Integer.MAX_VALUE / 2);
                if (ProfileController.isDueToLevelUp(villager)) {
                    problems.add(who + ": a Master villager reports a further level-up");
                }

                // Cure-grade reputation, as curing a zombie villager leaves it.
                villager.getGossips().add(player.getUUID(), GossipType.MAJOR_POSITIVE, 20);
                villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, 25);
                int reputation = villager.getPlayerReputation(player);
                MerchantAccess.open(player, villager);

                for (MerchantOffer offer : villager.getOffers()) {
                    offersChecked++;
                    int expected = -(int) Math.floor(reputation * offer.getPriceMultiplier());
                    if (offer.getSpecialPriceDiff() != expected) {
                        problems.add(who + " " + item(offer.getResult()) + ": cure discount "
                                + offer.getSpecialPriceDiff() + ", vanilla gives " + expected);
                    }
                    if (offer.getCostA().getCount() < 1) {
                        problems.add(who + " " + item(offer.getResult()) + ": costs "
                                + offer.getCostA().getCount() + " after the discount");
                    }
                }
            } catch (Exception e) {
                problems.add(who + ": threw " + e);
            } finally {
                player.closeContainer();
                villager.discard();
            }
        }

        int professions = tradingProfessions(level).size();
        if (professions < MIN_PROFESSIONS) problems.add("only " + professions + " trading professions found");
        if (offersChecked == 0) problems.add("no offers were checked");
        report(helper, problems, professions + " professions, " + offersChecked + " cured offers checked");
    }

    /** Every registered profession that trades — read from the registry, not a hard-coded list. */
    private static List<VillagerProfession> tradingProfessions(ServerLevel level) {
        return sorted(BuiltInRegistries.VILLAGER_PROFESSION)
                .stream()
                .filter(p -> p != VillagerProfession.NONE && p != VillagerProfession.NITWIT)
                .toList();
    }

    /** Registry order isn't guaranteed; sort so a failure report reads the same every run. */
    private static <T> List<T> sorted(Registry<T> registry) {
        return registry.stream()
                .sorted(java.util.Comparator.comparing(t -> registry.getKey(t).toString()))
                .toList();
    }

    private static Villager spawn(GameTestHelper helper, VillagerProfession prof,
                                  VillagerType type, int villagerLevel) {
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData()
                .setType(type)
                .setProfession(prof)
                .setLevel(villagerLevel));
        return villager;
    }

    /** null when the generated offer is the one the card showed; otherwise what differs. */
    private static String describeMismatch(MerchantOffer shown, MerchantOffer got) {
        if (!same(shown.getBaseCostA(), got.getBaseCostA())) {
            return item(shown.getBaseCostA()) + " as cost, gives " + item(got.getBaseCostA());
        }
        if (!same(shown.getCostB(), got.getCostB())) {
            return item(shown.getCostB()) + " as second cost, gives " + item(got.getCostB());
        }
        if (!same(shown.getResult(), got.getResult())) {
            return item(shown.getResult()) + " as result, gives " + item(got.getResult());
        }
        if (got.getBaseCostA().getCount() < 1 || got.getResult().isEmpty()) {
            return "an offer with no cost or no result";
        }
        return null;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return a.getCount() == b.getCount() && ItemStack.isSameItemSameTags(withoutMapId(a), withoutMapId(b));
    }

    /**
     * Explorer maps: every generated map gets a fresh map number, and vanilla's structure search
     * skips structures an earlier map already targeted, so the card's preview map and the delivered
     * map point at different structures of the same kind. The card promises the map kind (its
     * name), so compare maps without the number and the target marker. Only bites where the test
     * world has the structures: Forge's 1.20.1 test world does, Fabric's does not.
     */
    private static ItemStack withoutMapId(ItemStack stack) {
        if (!stack.is(Items.FILLED_MAP) || stack.getTag() == null) return stack;
        ItemStack copy = stack.copy();
        copy.getTag().remove("map");
        copy.getTag().remove("Decorations");
        return copy;
    }

    private static String item(ItemStack stack) {
        return stack.isEmpty() ? "nothing" : stack.getCount() + "x " + stack.getHoverName().getString();
    }

    private static String name(VillagerProfession prof) {
        return BuiltInRegistries.VILLAGER_PROFESSION.getKey(prof).getPath();
    }

    private static String name(VillagerType type) {
        return BuiltInRegistries.VILLAGER_TYPE.getKey(type).getPath();
    }

    private static void report(GameTestHelper helper, List<String> problems, String summary) {
        if (problems.isEmpty()) {
            TradeOptimizer.LOGGER.info("[sweep] clean: {}", summary);
            helper.succeed();
            return;
        }
        StringBuilder sb = new StringBuilder(problems.size() + " problem(s), " + summary + ":");
        for (int i = 0; i < Math.min(problems.size(), MAX_REPORTED); i++) {
            sb.append("\n  - ").append(problems.get(i));
        }
        if (problems.size() > MAX_REPORTED) sb.append("\n  ... and ").append(problems.size() - MAX_REPORTED).append(" more");
        helper.fail(sb.toString());
    }
}
