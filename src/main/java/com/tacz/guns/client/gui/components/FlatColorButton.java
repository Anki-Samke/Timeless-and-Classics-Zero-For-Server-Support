package com.tacz.guns.client.gui.components;

import com.tacz.guns.client.gui.theme.Mw4Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.List;

public class FlatColorButton extends Button {
    private boolean isSelect = false;
    private List<Component> tooltips;

    public FlatColorButton(int pX, int pY, int pWidth, int pHeight, Component pMessage, OnPress pOnPress) {
        super(pX, pY, pWidth, pHeight, pMessage, pOnPress, DEFAULT_NARRATION);
    }

    public FlatColorButton setTooltips(String key) {
        tooltips = Collections.singletonList(Component.translatable(key));
        return this;
    }

    public FlatColorButton setTooltips(List<Component> tooltips) {
        this.tooltips = tooltips;
        return this;
    }

    public FlatColorButton setTooltips(Component... tooltips) {
        this.tooltips = List.of(tooltips);
        return this;
    }

    public void renderToolTip(GuiGraphics graphics, Screen screen, int pMouseX, int pMouseY) {
        if (this.isHovered && tooltips != null) {
            graphics.renderComponentTooltip(screen.getMinecraft().font, tooltips, pMouseX, pMouseY);
        }
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float pPartialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int x = this.getX(), y = this.getY(), w = this.width, h = this.height;

        // MW4: 扁平深色行 + 橄榄色选中/悬停指示条，硬边无圆角
        Mw4Theme.rect(graphics, x, y, w, h, isSelect ? 0xF0242B22 : Mw4Theme.PANEL);
        if (!this.active) {
            Mw4Theme.hLine(graphics, x, y, w, Mw4Theme.LINE);
            this.renderScrollingString(graphics, font, 2, Mw4Theme.TEXT_FAINT);
        } else if (isSelect || this.isHoveredOrFocused()) {
            Mw4Theme.rect(graphics, x, y, 3, h, Mw4Theme.ACCENT);
            Mw4Theme.hLine(graphics, x, y, w, Mw4Theme.ACCENT_DIM);
            Mw4Theme.hLine(graphics, x, y + h - 1, w, Mw4Theme.ACCENT_DIM);
            this.renderScrollingString(graphics, font, 2, Mw4Theme.TEXT);
        } else {
            Mw4Theme.hLine(graphics, x, y, w, Mw4Theme.LINE);
            this.renderScrollingString(graphics, font, 2, Mw4Theme.TEXT_DIM);
        }
        this.renderToolTip(graphics, minecraft.screen, mouseX, mouseY);
    }

    public void setSelect(boolean select) {
        isSelect = select;
    }
}
