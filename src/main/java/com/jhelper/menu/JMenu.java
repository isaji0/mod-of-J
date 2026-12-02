package com.jhelper.menu;

import com.jhelper.entity.JEntity;
import com.jhelper.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Окно J: инвентарь на 10 слотов, окошко «Образец» и кнопки команд (их рисует JScreen). */
public class JMenu extends AbstractContainerMenu {

    public static final int GHOST_INDEX = 10;   // окошко «Образец» для команды «Добудь»
    private final JEntity j;

    /** Клиент: окно открылось, сервер прислал номер J. */
    public JMenu(int id, Inventory inv, FriendlyByteBuf data) {
        this(id, inv, lookup(inv, data.readInt()));
    }

    private static JEntity lookup(Inventory inv, int entityId) {
        Entity e = inv.player.level().getEntity(entityId);
        return e instanceof JEntity je ? je : null;
    }

    public JMenu(int id, Inventory inv, JEntity j) {
        super(ModMenus.J_MENU.get(), id);
        this.j = j;
        Container store = j != null ? j.getInventory() : new SimpleContainer(10);
        Container sample = j != null ? j.getSampleBox() : new SimpleContainer(1);

        // 10 слотов J (индексы 0..9)
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 5; c++) {
                this.addSlot(new Slot(store, c + r * 5, 19 + c * 18, 100 + r * 18));
            }
        }
        // «Образец» (индекс 10): сюда кладётся копия предмета, который надо добыть
        this.addSlot(new Slot(sample, 0, 151, 109) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        // инвентарь игрока (индексы 11..46)
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                this.addSlot(new Slot(inv, c + r * 9 + 9, 19 + c * 18, 150 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inv, c, 19 + c * 18, 208));
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId == GHOST_INDEX) {
            ItemStack carried = this.getCarried();
            Slot s = this.slots.get(GHOST_INDEX);
            if (carried.isEmpty()) {
                s.set(ItemStack.EMPTY);
            } else {
                ItemStack copy = carried.copy();
                copy.setCount(1);
                s.set(copy);
            }
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == GHOST_INDEX || index < 0 || index >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 10) {
            if (!this.moveItemStackTo(stack, 11, 47, true)) return ItemStack.EMPTY;
        } else {
            if (!this.moveItemStackTo(stack, 0, 10, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Нажата кнопка 1..6 в окне. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (j == null || !(player instanceof ServerPlayer sp)) return false;
        if (id < 1 || id > 6) return false;
        j.menuCommand(sp, id);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return j != null && j.isAlive() && player.distanceToSqr(j) < 100.0;
    }
}
