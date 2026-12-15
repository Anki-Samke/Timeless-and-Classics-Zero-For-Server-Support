package com.tacz.guns.client.gui.components.refit;

import com.tacz.guns.client.gui.theme.Mw4Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class RefitUnloadButton extends Button implements IComponentTooltip {
    public RefitUnloadButton(int pX, int pY, Button.OnPress pOnPress) {
        super(pX, pY, 8, 8, Component.empty(), pOnPress, DEFAULT_NARRATION);
    }

    @Override
    public void renderWidget(@Nonnull GuiGraphics graphics, int pMouseX, int pMouseY, float pPartialTick) {
        int x = getX(), y = getY();
        boolean hover = isHoveredOrFocused();
        Mw4Theme.rect(graphics, x, y, width, height, hover ? 0xF03A1E1A : Mw4Theme.PANEL);
        int color = hover ? Mw4Theme.WARN : Mw4Theme.TEXT_DIM;
        for (int i = 0; i < 5; i++) {
            Mw4Theme.rect(graphics, x + 2 + i, y + 2 + i, 1, 1, color);
            Mw4Theme.rect(graphics, x + 6 - i, y + 2 + i, 1, 1, color);
        }
    }

    @Override
    public void renderTooltip(Consumer<List<Component>> consumer) {
        if (this.isHoveredOrFocused()) {
            consumer.accept(Collections.singletonList(Component.translatable("tooltip.tacz.refit.unload")));
        }
    }
}
