package com.tom.tradeoptimizer.client.ui;

import com.tom.tradeoptimizer.client.platform.ClientServices;
import com.tom.tradeoptimizer.network.ResetVillagerC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

/**
 * Confirmation gate for the Reset button. Sends ResetVillagerC2S on confirm.
 */
public final class ResetConfirmScreen extends Screen {

    private final UUID villagerId;
    private final Screen back;
    private String l1 = "";
    private String l2 = "";
    private String l3 = "";

    public ResetConfirmScreen(UUID villagerId, Screen back) {
        super(Component.translatable("tradeoptimizer.reset.title"));
        this.villagerId = villagerId;
        this.back = back;
    }

    @Override
    protected void init() {
        super.init();
        l1 = Component.translatable("tradeoptimizer.reset.line1").getString();
        l2 = Component.translatable("tradeoptimizer.reset.line2").getString();
        l3 = Component.translatable("tradeoptimizer.reset.line3").getString();
        addRenderableWidget(Button.builder(Component.translatable("tradeoptimizer.picker.reset"), b -> doReset())
                .bounds(this.width / 2 - 84, this.height / 2 + 10, 80, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("tradeoptimizer.picker.cancel"), b -> minecraft.setScreen(back))
                .bounds(this.width / 2 + 4, this.height / 2 + 10, 80, 20)
                .build());
    }

    private void doReset() {
        ClientServices.NETWORK.sendToServer(new ResetVillagerC2S(villagerId));
        // Close back to the world — server will message the player.
        minecraft.setScreen(null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // 1.20.1's Screen.render draws widgets only; the backdrop is the screen's job.
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        g.drawString(this.font, l1, this.width / 2 - this.font.width(l1) / 2, this.height / 2 - 30, 0xFFFFFFFF);
        g.drawString(this.font, l2, this.width / 2 - this.font.width(l2) / 2, this.height / 2 - 18, 0xFFFFFFFF);
        g.drawString(this.font, l3, this.width / 2 - this.font.width(l3) / 2, this.height / 2 - 6, 0xFFAAAAAA);
    }

    /** Esc behaves like Cancel: back to the trade screen, whose own close ends the trade session. */
    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
