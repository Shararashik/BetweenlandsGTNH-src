package wod.blbackport.entity.draeton;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import wod.blbackport.content.DraetonItems;

/** 1.12 ContainerDraetonUpgrades (6 puller slots, 4 utility upgrade slots, the anchor slot), ContainerDraetonBurner, furnace, pouch and crafting upgrades. */
public final class DraetonContainers {

    private DraetonContainers() {}

    private static void playerSlots(Container c, InventoryPlayer inv, int top, int hotbar, java.util.List<Slot> out) {
        for (int y = 0; y < 3; y++) for (int x = 0; x < 9; x++) out.add(new Slot(inv, x + y * 9 + 9, 11 + x * 18, top + y * 18));
        for (int x = 0; x < 9; x++) out.add(new Slot(inv, x, 11 + x * 18, hotbar));
    }

    public static class PullerSlot extends Slot {
        private final EntityDraeton draeton;
        private final int index;

        PullerSlot(EntityDraeton d, int index, int x, int y) {
            super(d.pullers, index, x, y);
            this.draeton = d;
            this.index = index;
        }

        @Override
        public boolean isItemValid(ItemStack s) { return DraetonItems.isPullerItem(s); } // isItemValid

        @Override
        public int getSlotStackLimit() { return 1; } // getSlotStackLimit

        @Override
        public void onSlotChanged() { // onSlotChanged
            super.onSlotChanged();
            this.draeton.onPullerSlotChanged(this.index);
        }
    }

    /** Utility upgrade slots 0..3 (pouch, crafting, furnace) and the anchor slot 4. */
    public static class UpgradeSlot extends Slot {
        final int index;

        UpgradeSlot(EntityDraeton d, int index, int x, int y) {
            super(d.up.inv, index, x, y);
            this.index = index;
        }

        @Override
        public boolean isItemValid(ItemStack s) {
            return this.index == 4 ? DraetonItems.isAnchorUpgrade(s) : DraetonItems.isUtilityUpgrade(s);
        }

        @Override
        public int getSlotStackLimit() { return 1; }
    }

    private abstract static class Base extends Container {
        final EntityDraeton draeton;
        final int own;

        Base(EntityDraeton d, int own) {
            this.draeton = d;
            this.own = own;
        }

        void add(java.util.List<Slot> slots) {
            for (Slot s : slots) this.addSlotToContainer(s); // addSlotToContainer
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { // canInteractWith
            return !this.draeton.isDead && this.draeton.getDistanceSqToEntity(p) <= 64.0D;
        }

        abstract boolean accepts(ItemStack s);

        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int index) { // transferStackInSlot
            Slot slot = (Slot) this.inventorySlots.get(index);
            if (slot == null || !slot.getHasStack()) return null;
            ItemStack s = slot.getStack();
            ItemStack copy = s.copy();
            if (index < this.own) {
                if (!this.mergeItemStack(s, this.own, this.inventorySlots.size(), true)) return null;
            } else if (this.accepts(s)) {
                if (!this.mergeOwn(s)) return null;
            } else {
                return null;
            }
            if (s.stackSize == 0) slot.putStack(null); else slot.onSlotChanged();
            return copy;
        }

        /** Into the first free own slot that accepts it (puller slots hold one each). */
        boolean mergeOwn(ItemStack s) {
            return this.mergeItemStack(s, 0, this.own, false);
        }
    }

    public static class Pullers extends Base {
        public Pullers(InventoryPlayer inv, EntityDraeton d) {
            super(d, 11);
            int[][] pos = {{8, 23}, {30, 16}, {52, 12}, {114, 12}, {136, 16}, {158, 23}};
            for (int i = 0; i < 6; i++) this.addSlotToContainer(new PullerSlot(d, i, pos[i][0], pos[i][1]));
            int[][] up = {{52, 53}, {114, 53}, {52, 110}, {114, 110}, {83, 81}};
            for (int i = 0; i < 5; i++) this.addSlotToContainer(new UpgradeSlot(d, i, up[i][0], up[i][1]));
            java.util.List<Slot> l = new java.util.ArrayList<Slot>();
            playerSlots(this, inv, 175, 233, l);
            this.add(l);
        }

        @Override
        boolean accepts(ItemStack s) { return DraetonItems.isPullerItem(s) || DraetonItems.isUtilityUpgrade(s) || DraetonItems.isAnchorUpgrade(s); }

        @Override
        boolean mergeOwn(ItemStack s) {
            for (int i = 0; i < 11 && s.stackSize > 0; i++) {
                Slot slot = (Slot) this.inventorySlots.get(i);
                if (slot.getHasStack() || !slot.isItemValid(s)) continue;
                ItemStack one = s.splitStack(1); // splitStack
                slot.putStack(one); // putStack -> onSlotChanged
                return true;
            }
            return false;
        }
    }

    public static class Burner extends Base {
        public Burner(InventoryPlayer inv, EntityDraeton d) {
            super(d, 1);
            IInventory b = d.burnerInv;
            this.addSlotToContainer(new Slot(b, 0, 83, 85) {
                @Override
                public boolean isItemValid(ItemStack s) { return DraetonItems.isSulfur(s); }
            });
            java.util.List<Slot> l = new java.util.ArrayList<Slot>();
            playerSlots(this, inv, 141, 199, l);
            this.add(l);
        }

        @Override
        boolean accepts(ItemStack s) { return DraetonItems.isSulfur(s); }
    }

    private static boolean stillThere(EntityDraeton d, EntityPlayer p, int slot, ItemStack s) {
        return !d.isDead && d.getDistanceSqToEntity(p) <= 64.0D && s != null && d.up.inv.getStackInSlot(slot) == s;
    }

    /** 1.12 ContainerDraetonFurnace: the BL sulfur furnace of an upgrade slot. */
    public static class Furnace extends thebetweenlands.inventory.container.ContainerBLFurnace {
        private final EntityDraeton draeton;
        private final int index;
        private final ItemStack upgrade;

        public Furnace(EntityPlayer p, EntityDraeton d, int index) {
            super(p.inventory, d.up.furnaces[index]);
            this.draeton = d;
            this.index = index;
            this.upgrade = d.up.inv.getStackInSlot(index);
            if (!d.worldObj.isRemote) d.up.openStorage(index);
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { return stillThere(this.draeton, p, this.index, this.upgrade) && DraetonItems.isFurnaceUpgrade(this.upgrade); }

        @Override
        public void onContainerClosed(EntityPlayer p) { // onContainerClosed
            super.onContainerClosed(p);
            if (!this.draeton.worldObj.isRemote) this.draeton.up.closeStorage(this.index);
        }
    }

    /** 1.12 ContainerDraetonPouch: the lurker skin pouch in an upgrade slot (its items stay in the pouch, as in a hand). */
    public static class Pouch extends thebetweenlands.inventory.container.ContainerLurkerSkinPouch {
        private final EntityDraeton draeton;
        private final int index;
        private final ItemStack pouch;

        Pouch(EntityPlayer p, EntityDraeton d, int index, ItemStack pouch) {
            super(p, p.inventory, new thebetweenlands.items.equipment.ItemBasicInventory(pouch, 9 + pouch.getItemDamage() * 9,
                    net.minecraft.util.StatCollector.translateToLocal("container.lurkerSkinPouch")));
            this.draeton = d;
            this.index = index;
            this.pouch = pouch;
            if (!d.worldObj.isRemote) d.up.openStorage(index);
        }

        public static Pouch create(EntityPlayer p, EntityDraeton d, int index) {
            ItemStack s = d.up.get(index);
            if (!DraetonItems.isStorageUpgrade(s)) return null;
            if (d.worldObj.isRemote) s = s.copy(); // the client sees the server's slots anyway
            return new Pouch(p, d, index, s);
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { return stillThere(this.draeton, p, this.index, this.pouch); }

        @Override
        public void onContainerClosed(EntityPlayer p) {
            super.onContainerClosed(p);
            if (!this.draeton.worldObj.isRemote) this.draeton.up.closeStorage(this.index);
        }
    }

    /** 1.12 ContainerDraetonWorkbench: a crafting grid while the crafting upgrade is there. */
    public static class Crafting extends net.minecraft.inventory.ContainerWorkbench {
        private final EntityDraeton draeton;
        private final int index;
        private final ItemStack upgrade;

        public Crafting(EntityPlayer p, EntityDraeton d, int index) {
            super(p.inventory, d.worldObj, 0, 0, 0);
            this.draeton = d;
            this.index = index;
            this.upgrade = d.up.inv.getStackInSlot(index);
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { return stillThere(this.draeton, p, this.index, this.upgrade) && DraetonItems.isCraftingUpgrade(this.upgrade); }
    }
}
