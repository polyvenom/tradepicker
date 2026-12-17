package com.tom.tradeoptimizer.client.ui;

import com.tom.tradeoptimizer.config.TradeOptimizerConfig;
import com.tom.tradeoptimizer.config.TradeOptimizerConfig.GearEnchantMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/**
 * Config screen for Trade Picker. Reachable from ModMenu (if installed).
 *
 * The config is server-authoritative: this screen edits it in singleplayer or on a locally
 * hosted server; on a remote dedicated server, edit config/tradeoptimizer.json there.
 */
public class TradePickerConfigScreen extends Screen {

    private static final int CHECKBOX_W = 300;
    private static final int BUTTON_W   = 150;
    private static final int BUTTON_H   = 20;

    private final Screen parent;

    public TradePickerConfigScreen(Screen parent) {
        super(Component.translatable("tradeoptimizer.config.title"));
        this.parent = parent;
    }

    /** Professions whose enchanted-gear / tipped-arrow trades support per-profession cost scaling. */
    private static final String[] ENCHANT_PROFESSIONS = {
            "minecraft:armorer", "minecraft:weaponsmith", "minecraft:toolsmith",
            "minecraft:fletcher", "minecraft:fisherman"
    };

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int leftX   = centerX - CHECKBOX_W / 2;

        this.addRenderableWidget(new StringWidget(
                leftX, 12, CHECKBOX_W, 20, this.getTitle(), this.font));

        this.addRenderableWidget(checkbox(leftX, 38, Component.translatable("tradeoptimizer.config.vanillaPricing"),
                TradeOptimizerConfig.get().vanillaPricing(), Component.translatable("tradeoptimizer.config.vanillaPricing.tip"),
                v -> TradeOptimizerConfig.get().setVanillaPricing(v)));

        this.addRenderableWidget(checkbox(leftX, 60, Component.translatable("tradeoptimizer.config.vanillaBookLimits"),
                TradeOptimizerConfig.get().vanillaBookLimits(), Component.translatable("tradeoptimizer.config.vanillaBookLimits.tip"),
                v -> TradeOptimizerConfig.get().setVanillaBookLimits(v)));

        this.addRenderableWidget(checkbox(leftX, 82, Component.translatable("tradeoptimizer.config.hidePickedTrades"),
                TradeOptimizerConfig.get().hidePickedTrades(), Component.translatable("tradeoptimizer.config.hidePickedTrades.tip"),
                v -> TradeOptimizerConfig.get().setHidePickedTrades(v)));

        this.addRenderableWidget(Button.builder(gearModeLabel(), btn -> {
                    GearEnchantMode next = TradeOptimizerConfig.get().gearEnchantMode() == GearEnchantMode.SINGLE
                            ? GearEnchantMode.HEADLINE : GearEnchantMode.SINGLE;
                    TradeOptimizerConfig.get().setGearEnchantMode(next);
                    btn.setMessage(gearModeLabel());
                })
                .bounds(leftX, 106, CHECKBOX_W, BUTTON_H)
                .tooltip(Tooltip.create(Component.translatable("tradeoptimizer.config.gearMode.tip")))
                .build());

        this.addRenderableWidget(new StringWidget(
                leftX, 134, CHECKBOX_W, 12,
                Component.translatable("tradeoptimizer.config.costScaling"), this.font));
        int colW = CHECKBOX_W / 2;
        for (int i = 0; i < ENCHANT_PROFESSIONS.length; i++) {
            String profId = ENCHANT_PROFESSIONS[i];
            String profPath = profId.substring(profId.indexOf(':') + 1);
            int x = leftX + (i % 2) * colW;
            int y = 150 + (i / 2) * 22;
            this.addRenderableWidget(checkbox(x, y, Component.translatable("entity.minecraft.villager." + profPath),
                TradeOptimizerConfig.get().isCostScaling(profId), Component.translatable("tradeoptimizer.config.costScaling.tip"),
                v -> TradeOptimizerConfig.get().setCostScaling(profId, v)));
        }

        this.addRenderableWidget(Button.builder(
                        Component.translatable("tradeoptimizer.config.done"),
                        btn -> this.onClose())
                .bounds(centerX - BUTTON_W / 2, this.height - 28, BUTTON_W, BUTTON_H)
                .build());
    }

    /**
     * 1.20.1 has no Checkbox.builder / onValueChange: subclass and hook onPress. The width covers
     * the label so clicking the text toggles it, as the builder's checkbox does.
     */
    private Checkbox checkbox(int x, int y, Component label, boolean selected, Component tip,
                              Consumer<Boolean> onChange) {
        Checkbox cb = new Checkbox(x, y, 24 + this.font.width(label), 20, label, selected) {
            @Override
            public void onPress() {
                super.onPress();
                onChange.accept(this.selected());
            }
        };
        cb.setTooltip(Tooltip.create(tip));
        return cb;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // 1.20.1's Screen.render draws widgets only; the backdrop is the screen's job.
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
    }

    private static Component gearModeLabel() {
        String key = TradeOptimizerConfig.get().gearEnchantMode() == GearEnchantMode.SINGLE
                ? "tradeoptimizer.config.gearMode.single"
                : "tradeoptimizer.config.gearMode.headline";
        return Component.translatable("tradeoptimizer.config.gearMode", Component.translatable(key));
    }

    /** Runs whenever the screen is replaced (Escape and Done both go through setScreen): persist once. */
    @Override
    public void removed() {
        TradeOptimizerConfig.get().save();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(this.parent);
    }
}
