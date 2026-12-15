package com.tacz.guns.client.gui.components.refit;

import com.tacz.guns.client.gui.theme.Mw4Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class RefitTurnPageButton extends Button implements IComponentTooltip {
    private final boolean isUpPage;

    public RefitTurnPageButton(int pX, int pY, boolean isUpPage, OnPress pOnPress) {
        super(pX, pY, 18, 8, Component.empty(), pOnPress, DEFAULT_NARRATION);
        this.isUpPage = isUpPage;
    }

    @Override
    public void renderWidget(@Nonnull GuiGraphics graphics, int pMouseX, int pMouseY, float pPartialTick) {
        int x = getX(), y = getY();
        boolean hover = isHoveredOrFocused();
        Mw4Theme.rect(graphics, x, y, width, height, hover ? 0xF0242B22 : Mw4Theme.PANEL);
        Mw4Theme.hLine(graphics, x, y, width, hover ? Mw4Theme.ACCENT : Mw4Theme.LINE);
        int color = hover ? Mw4Theme.ACCENT : Mw4Theme.TEXT_DIM;
        int mid = x + width / 2;
        if (isUpPage) {
            Mw4Theme.rect(graphics, mid - 3, y + 5, 7, 1, color);
            Mw4Theme.rect(graphics, mid - 2, y + 4, 5, 1, color);
            Mw4Theme.rect(graphics, mid - 1, y + 3, 3, 1, color);
        } else {
            Mw4Theme.rect(graphics, mid - 3, y + 2, 7, 1, color);
            Mw4Theme.rect(graphics, mid - 2, y + 3, 5, 1, color);
            Mw4Theme.rect(graphics, mid - 1, y + 4, 3, 1, color);
        }
    }

    @Override
    public void renderTooltip(Consumer<List<Component>> consumer) {
        if (this.isHoveredOrFocused()) {
            String key = isUpPage ? "tooltip.tacz.page.previous" : "tooltip.tacz.page.next";
            consumer.accept(Collections.singletonList(Component.translatable(key)));
        }
    }
}
