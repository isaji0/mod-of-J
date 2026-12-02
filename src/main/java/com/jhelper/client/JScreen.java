package com.jhelper.client;

import com.jhelper.menu.JMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Окно J: 6 кнопок команд, образец для «Добудь», его инвентарь на 10 слотов и твой инвентарь. */
public class JScreen extends AbstractContainerScreen<JMenu> {

    private static final String[] LABELS = {
            "Следуй за мной", "Защищай меня", "Добудь образец",
            "Строим дом", "Иди убей", "Сиди тут"
    };

    public JScreen(JMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 200;
        this.imageHeight = 232;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 19;
        this.inventoryLabelY = 139;
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < LABELS.length; i++) {
            final int id = i + 1;
            int col = i % 2;
            int row = i / 2;
            this.addRenderableWidget(Button.builder(Component.literal(LABELS[i]), b -> press(id))
                    .bounds(this.leftPos + 8 + col * 95, this.topPos + 20 + row * 24, 92, 20)
                    .build());
        }
    }

    private void press(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        g.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF1E1E1E);
        g.fill(x + 2, y + 2, x + this.imageWidth - 2, y + this.imageHeight - 2, 0xFFC6C6C6);
        for (Slot s : this.menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF373737);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        g.drawString(this.font, "Инвентарь J", 19, 89, 0x404040, false);
        g.drawString(this.font, "Образец", 143, 97, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
