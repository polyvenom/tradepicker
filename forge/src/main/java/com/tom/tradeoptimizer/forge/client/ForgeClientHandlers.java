package com.tom.tradeoptimizer.forge.client;

import com.tom.tradeoptimizer.client.state.ClientLastVillager;
import com.tom.tradeoptimizer.client.ui.TradePickerConfigScreen;
import com.tom.tradeoptimizer.client.ui.TradePickerScreen;
import com.tom.tradeoptimizer.network.OpenPickerS2C;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Client-only Forge hooks, loaded lazily (from the Dist.CLIENT branch and the clientbound
 * payload handler) so a dedicated server never touches it.
 */
public final class ForgeClientHandlers {
    private ForgeClientHandlers() {}

    /** Register client-side hooks: the config screen and last-villager tracking for the Reset button. */
    public static void initClient() {
        // The "Config" button in Forge's mod list (Fabric uses ModMenu).
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new TradePickerConfigScreen(parent)));

        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (!event.getLevel().isClientSide()) return;
            if (event.getTarget() instanceof Villager v) {
                ClientLastVillager.set(v.getUUID());
            } else {
                // Wandering Trader or anything else: Reset must not target an earlier villager.
                ClientLastVillager.clear();
            }
        });

        // A villager from another world or server never owns a merchant screen (#18).
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> ClientLastVillager.clear());
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientLastVillager.clear());
    }

    /** Clientbound OPEN_PICKER handler — opens the picker screen. */
    public static void openPicker(OpenPickerS2C payload) {
        Minecraft.getInstance().setScreen(new TradePickerScreen(payload));
    }
}
