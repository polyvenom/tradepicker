package com.tom.tradeoptimizer.villager;

import com.tom.tradeoptimizer.gametest.MockPlayers;
import com.tom.tradeoptimizer.trade.AvailableTrade;
import com.tom.tradeoptimizer.trade.OfferFactory;
import com.tom.tradeoptimizer.trade.TradeKey;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Guards the held level-up: a managed villager's rank must not move until the player has picked
 * that rank's trades, and then it must move as part of the same submit.
 *
 * VillagerLevelUpMixin cancels vanilla's increaseMerchantCareer for managed villagers, so nothing
 * else raises the rank: the "rank actually rises" assertion below is the load-bearing one.
 */
public class LevelUpHoldGameTest {

    /** Vanilla's own threshold: enough XP banked and the rank still allowed to rise. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void readinessMatchesVanillaThreshold(GameTestHelper helper) {
        Villager villager = spawnFarmer(helper, 1);

        villager.setVillagerXp(0);
        helper.assertFalse(ProfileController.isDueToLevelUp(villager),
                Component.literal("a villager with no XP is not due to level up"));

        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(1));
        helper.assertTrue(ProfileController.isDueToLevelUp(villager),
                Component.literal("a villager at the level-1 XP bar is due to level up"));

        helper.succeed();
    }

    /** A villager at max rank is never due, however much XP it banks. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void maxRankIsNeverDue(GameTestHelper helper) {
        Villager villager = spawnFarmer(helper, 5);
        villager.setVillagerXp(Integer.MAX_VALUE / 2);

        helper.assertFalse(ProfileController.isDueToLevelUp(villager),
                Component.literal("a master villager can't level up regardless of XP"));

        helper.succeed();
    }

    /** Picking for the pending rank grants it — rank and trades land together. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void submittingThePendingLevelGrantsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = spawnFarmer(helper, 1);
        UUID villagerId = villager.getUUID();
        ServerPlayer owner = MockPlayers.near(helper);

        ProfileController.onPickerSubmit(owner, villagerId, 1, firstTwoPicks(level, villager, 1, helper));
        helper.assertValueEqual(villager.getVillagerData().level(), 1,
                Component.literal("rank after picking level 1"));

        // Bank the XP vanilla would have levelled on. The mixin holds the rank, so it only moves
        // when the player picks for it.
        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(1));
        helper.assertValueEqual(villager.getVillagerData().level(), 1,
                Component.literal("rank while the level-up is held"));

        ProfileController.onPickerSubmit(owner, villagerId, 2, firstTwoPicks(level, villager, 2, helper));
        helper.assertValueEqual(villager.getVillagerData().level(), 2,
                Component.literal("rank after picking the pending level"));

        VillagerProfile profile = VillagerProfileState.get(level).get(villagerId);
        helper.assertTrue(profile != null && profile.isFilled(2),
                Component.literal("the pending level's picks must be stored"));

        helper.succeed();
    }

    /** Without the XP for it, a submit one rank ahead is rejected and the rank stays put. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void submittingAheadWithoutXpIsRejected(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = spawnFarmer(helper, 1);
        UUID villagerId = villager.getUUID();
        ServerPlayer owner = MockPlayers.near(helper);

        ProfileController.onPickerSubmit(owner, villagerId, 1, firstTwoPicks(level, villager, 1, helper));
        villager.setVillagerXp(0);

        ProfileController.onPickerSubmit(owner, villagerId, 2, firstTwoPicks(level, villager, 2, helper));
        helper.assertValueEqual(villager.getVillagerData().level(), 1,
                Component.literal("rank after a submit that hadn't earned the level"));

        VillagerProfile profile = VillagerProfileState.get(level).get(villagerId);
        helper.assertTrue(profile != null && !profile.isFilled(2),
                Component.literal("picks for an unearned level must not be stored"));

        helper.succeed();
    }

    /**
     * A rank with nothing to choose must still be granted.
     *
     * When a rank's pool holds no more trades than the player must pick, the mod fills it
     * automatically, writing picks directly rather than through onPickerSubmit. That path must
     * still grant the level, since nothing else raises the rank (e.g. a librarian's single-trade
     * master rank).
     *
     * Farmer's master rank is the stable two-option pool here: game tests always run with
     * trade_rebalance on (see OwnershipGateGameTest), which rewrites librarian's trades.
     */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void autoProgressedRankIsStillGranted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = spawnFarmer(helper, 4);
        ServerPlayer owner = MockPlayers.near(helper);

        VillagerProfile profile = VillagerProfile.fresh(villager.getUUID(),
                "minecraft:farmer", owner.getUUID());
        for (int lvl = 1; lvl <= 4; lvl++) profile.setPicks(lvl, firstTwoPicks(level, villager, lvl, helper));
        VillagerProfileState.get(level).update(profile);

        // Earn the master rank, then ask for its picker the way onInteract does.
        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(4));
        helper.assertTrue(ProfileController.isDueToLevelUp(villager),
                Component.literal("precondition: the villager should be due for its master rank"));

        ProfileController.sendPicker(owner, villager, profile, 5);

        helper.assertValueEqual(villager.getVillagerData().level(), 5,
                Component.literal("rank after a no-choice level was auto-progressed"));
        helper.assertTrue(profile.isFilled(5),
                Component.literal("the auto-progressed rank's picks must be stored"));

        helper.succeed();
    }

    /**
     * A villager with the rank's XP earned and picks stored, but the rank never granted (older
     * saves), must be rescued on its next right-click. The picker treats a rank with stored picks
     * as done, and applyToVillager only walks levels up to the current rank, so the villager
     * would otherwise stay a rank short with those picks never reaching its offers.
     */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void villagerStuckByAnEarlierBuildIsRescued(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = spawnFarmer(helper, 4);
        ServerPlayer owner = MockPlayers.near(helper);

        VillagerProfile profile = VillagerProfile.fresh(villager.getUUID(),
                "minecraft:farmer", owner.getUUID());
        for (int lvl = 1; lvl <= 5; lvl++) profile.setPicks(lvl, firstTwoPicks(level, villager, lvl, helper));
        VillagerProfileState.get(level).update(profile);
        ProfileController.applyToVillager(level, villager, profile);
        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(4));
        int offersBefore = villager.getOffers().size();

        ProfileController.grantRanksAlreadyPicked(level, villager, profile);

        helper.assertValueEqual(villager.getVillagerData().level(), 5,
                Component.literal("rank of a stuck villager after the rescue"));
        helper.assertTrue(villager.getOffers().size() > offersBefore,
                Component.literal("the rescued rank's stored picks must reach the offer list"));

        helper.succeed();
    }

    /** The rescue only grants ranks that are both earned and already picked. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void rescueLeavesUnpickedOrUnearnedRanksAlone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = spawnFarmer(helper, 2);
        ServerPlayer owner = MockPlayers.near(helper);

        VillagerProfile profile = VillagerProfile.fresh(villager.getUUID(),
                "minecraft:farmer", owner.getUUID());
        for (int lvl = 1; lvl <= 2; lvl++) profile.setPicks(lvl, firstTwoPicks(level, villager, lvl, helper));
        VillagerProfileState.get(level).update(profile);

        // Earned but not picked: the picker has to run for it, not the rescue.
        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(2));
        ProfileController.grantRanksAlreadyPicked(level, villager, profile);
        helper.assertValueEqual(villager.getVillagerData().level(), 2, Component.literal("rank with the next rank unpicked"));

        // Picked but not earned: no rank without the XP for it.
        profile.setPicks(3, firstTwoPicks(level, villager, 3, helper));
        villager.setVillagerXp(0);
        ProfileController.grantRanksAlreadyPicked(level, villager, profile);
        helper.assertValueEqual(villager.getVillagerData().level(), 2, Component.literal("rank with the next rank unearned"));

        helper.succeed();
    }

    /** The grant only fires for the one rank above, and only once it's been earned. */
    @GameTest(structure = "fabric-gametest-api-v1:empty")
    public void grantOnlyAppliesToTheEarnedNextRank(GameTestHelper helper) {
        Villager villager = spawnFarmer(helper, 2);

        villager.setVillagerXp(0);
        helper.assertFalse(ProfileController.grantPendingLevel(villager, 3),
                Component.literal("no grant before the XP is earned"));

        villager.setVillagerXp(VillagerData.getMaxXpPerLevel(2));
        helper.assertFalse(ProfileController.grantPendingLevel(villager, 2),
                Component.literal("no grant for the rank the villager already holds"));
        helper.assertFalse(ProfileController.grantPendingLevel(villager, 4),
                Component.literal("no grant for a rank two steps ahead"));
        helper.assertValueEqual(villager.getVillagerData().level(), 2,
                Component.literal("rank after the rejected grants"));

        helper.assertTrue(ProfileController.grantPendingLevel(villager, 3),
                Component.literal("grant for the earned next rank"));
        helper.assertValueEqual(villager.getVillagerData().level(), 3,
                Component.literal("rank after the accepted grant"));

        helper.succeed();
    }

    private static Villager spawnFarmer(GameTestHelper helper, int villagerLevel) {
        ServerLevel level = helper.getLevel();
        var registries = level.registryAccess();
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        villager.setVillagerData(villager.getVillagerData()
                .withType(registries, VillagerType.PLAINS)
                .withProfession(registries, VillagerProfession.FARMER)
                .withLevel(villagerLevel));
        return villager;
    }

    private static List<TradeKey> firstTwoPicks(ServerLevel level, Villager villager,
                                                int merchantLevel, GameTestHelper helper) {
        List<AvailableTrade> available = OfferFactory.enumerate(level, villager, merchantLevel);
        helper.assertTrue(available.size() >= 2,
                Component.literal("farmer level " + merchantLevel + " needs >=2 trade options (got " + available.size() + ")"));
        List<TradeKey> picks = new ArrayList<>();
        picks.add(available.get(0).key());
        picks.add(available.get(1).key());
        return picks;
    }
}
