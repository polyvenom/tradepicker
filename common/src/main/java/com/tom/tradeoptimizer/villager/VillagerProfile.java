package com.tom.tradeoptimizer.villager;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tom.tradeoptimizer.TradeOptimizer;
import com.tom.tradeoptimizer.trade.TradeKey;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.trading.MerchantOffer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Per-villager record of how each level was filled.
 *
 *   id          — the villager's UUID
 *   profession  — registry name string, sanity check
 *   owner       — UUID of the player who first claimed this villager; only the owner (or an op)
 *                 may reset / re-pick. Empty on older saves: the next right-click claims it.
 *   picks       — levels the player chose: map<level, TradeKeys>
 *   legacy      — levels imported from a villager that already had vanilla-rolled trades:
 *                 map<level, raw MerchantOffers>
 *
 * A level is "filled" if either picks or legacy has entries for it.
 */
public record VillagerProfile(
        UUID id,
        String profession,
        Optional<UUID> owner,
        Map<Integer, List<TradeKey>> picks,
        Map<Integer, List<MerchantOffer>> legacy
) {

    public VillagerProfile {
        picks = new HashMap<>(picks);
        legacy = new HashMap<>(legacy);
    }

    /**
     * Level-keyed map codec. Levels are string keys on disk; parsing per entry (not through a key
     * codec) drops and logs a corrupted key instead of throwing mid-decode and losing the profile.
     */
    private static <V> Codec<Map<Integer, V>> levelMapCodec(Codec<V> valueCodec) {
        return Codec.unboundedMap(Codec.STRING, valueCodec).xmap(
                raw -> {
                    Map<Integer, V> out = new HashMap<>();
                    for (Map.Entry<String, V> e : raw.entrySet()) {
                        try {
                            out.put(Integer.parseInt(e.getKey()), e.getValue());
                        } catch (NumberFormatException ex) {
                            TradeOptimizer.LOGGER.warn(
                                    "Dropping villager-profile entry under malformed level key '{}'", e.getKey());
                        }
                    }
                    return out;
                },
                map -> {
                    Map<String, V> out = new HashMap<>();
                    for (Map.Entry<Integer, V> e : map.entrySet()) out.put(String.valueOf(e.getKey()), e.getValue());
                    return out;
                });
    }

    /** 1.20.1 has no MerchantOffer.CODEC: offers round-trip through their own NBT form. */
    private static final Codec<MerchantOffer> OFFER_CODEC =
            CompoundTag.CODEC.xmap(MerchantOffer::new, MerchantOffer::createTag);

    public static final Codec<VillagerProfile> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(VillagerProfile::id),
            Codec.STRING.fieldOf("prof").forGetter(VillagerProfile::profession),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(VillagerProfile::owner),
            levelMapCodec(TradeKey.CODEC.listOf())
                    .optionalFieldOf("picks", new HashMap<>()).forGetter(VillagerProfile::picks),
            levelMapCodec(OFFER_CODEC.listOf())
                    .optionalFieldOf("legacy", new HashMap<>()).forGetter(VillagerProfile::legacy)
    ).apply(inst, VillagerProfile::new));

    /** A level is filled if either lane has entries for it. */
    public boolean isFilled(int level) {
        List<TradeKey> p = picks.get(level);
        if (p != null && !p.isEmpty()) return true;
        List<MerchantOffer> l = legacy.get(level);
        return l != null && !l.isEmpty();
    }

    public List<TradeKey> picksFor(int level) {
        return picks.getOrDefault(level, List.of());
    }

    public List<MerchantOffer> legacyFor(int level) {
        return legacy.getOrDefault(level, List.of());
    }

    public void setPicks(int level, List<TradeKey> p) {
        // Picks override legacy for the same level.
        legacy.remove(level);
        picks.put(level, List.copyOf(p));
    }

    public void setLegacy(int level, List<MerchantOffer> offers) {
        legacy.put(level, List.copyOf(offers));
    }

    public static VillagerProfile fresh(UUID id, String profession) {
        return new VillagerProfile(id, profession, Optional.empty(), new HashMap<>(), new HashMap<>());
    }

    /** Fresh profile that already records its owner. */
    public static VillagerProfile fresh(UUID id, String profession, UUID owner) {
        return new VillagerProfile(id, profession, Optional.of(owner), new HashMap<>(), new HashMap<>());
    }

    /**
     * Return a copy filed under a new villager UUID (mob conversions spawn a new entity).
     */
    public VillagerProfile withId(UUID newId) {
        return new VillagerProfile(newId, profession, owner, picks, legacy);
    }

    /**
     * Return a copy carrying the given owner, picks/legacy unchanged.
     */
    public VillagerProfile withOwner(UUID newOwner) {
        return new VillagerProfile(id, profession, Optional.of(newOwner), picks, legacy);
    }
}
