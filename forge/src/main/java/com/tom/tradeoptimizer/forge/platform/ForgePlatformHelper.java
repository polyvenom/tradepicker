package com.tom.tradeoptimizer.forge.platform;

import com.tom.tradeoptimizer.mixin.AbstractVillagerAccessor;
import com.tom.tradeoptimizer.platform.IPlatformHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/** Forge implementation of the platform seam, discovered via META-INF/services. */
public final class ForgePlatformHelper implements IPlatformHelper {

    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public void setVillagerOffers(Villager villager, MerchantOffers offers) {
        ((AbstractVillagerAccessor) villager).tradeoptimizer$setOffers(offers);
    }
}
