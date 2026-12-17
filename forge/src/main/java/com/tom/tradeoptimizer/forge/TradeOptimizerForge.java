package com.tom.tradeoptimizer.forge;

import com.tom.tradeoptimizer.TradeOptimizer;
import com.tom.tradeoptimizer.forge.network.ForgeNetwork;
import com.tom.tradeoptimizer.villager.ProfileController;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Forge entry point. Registers Forge-specific networking and events, then runs the shared
 * loader-agnostic init. The picker logic itself lives in :common.
 */
@Mod("tradeoptimizer")
public final class TradeOptimizerForge {

    public TradeOptimizerForge() {
        ForgeNetwork.register();

        MinecraftForge.EVENT_BUS.addListener(TradeOptimizerForge::onEntityInteract);

        // Conversions mint a new UUID; re-key the profile so picks and ownership survive.
        MinecraftForge.EVENT_BUS.addListener((LivingConversionEvent.Post event) ->
                ProfileController.onMobConverted(event.getEntity(), event.getOutcome()));

        // Guarded so a dedicated server never classloads client code.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.tom.tradeoptimizer.forge.client.ForgeClientHandlers.initClient();
        }

        TradeOptimizer.init();
    }

    /**
     * When we handle the interaction (picker sent or merchant opened by us) cancel vanilla with a
     * SUCCESS result; otherwise leave the event alone so vanilla trades normally.
     */
    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        boolean weHandled = !ProfileController.onInteract(player, villager);
        if (weHandled) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
