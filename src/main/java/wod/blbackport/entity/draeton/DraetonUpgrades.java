package wod.blbackport.entity.draeton;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import wod.blbackport.GuiHandler;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.DraetonItems;

/**
 * Stage 8 item 7c: the Draeton's upgrades (1.12 EntityDraeton upgrade slots, anchor physics part, furnaces, pouches,
 * crafting). Slots 0..3 utility (lurker skin pouch, crafting upgrade, furnace upgrade), 4 anchor. The item frame / map
 * slot of 1.12 is left out (author: maps after the release).
 */
public class DraetonUpgrades {

    public static final int DW_UP0 = 21, DW_OPEN = 26, DW_ANCHOR = 27, DW_ANCHOR_LEN = 28;
    public static final float MIN_ANCHOR = 0.25F, MAX_ANCHOR = 8.0F;

    final EntityDraeton d;
    private boolean loading;
    public final InventoryBasic inv;
    public final DraetonFurnace[] furnaces = new DraetonFurnace[4];
    public final DraetonPart[] upgradeParts = new DraetonPart[4];
    public final DraetonPart anchorPart;

    // anchor (server physics)
    public EntityDraeton.PhysicsPart anchor;
    private int retractTicks;
    private boolean wasFixated;
    // anchor (client)
    public double anchorX, anchorY, anchorZ, prevAnchorX, prevAnchorY, prevAnchorZ;
    public boolean anchorKnown;
    private double targetX, targetY, targetZ;
    private float lastLen;
    private int pulleyTicks;
    // storage lids
    private final int[] users = new int[4];
    public final int[] prevOpen = new int[4], open = new int[4];

    DraetonUpgrades(EntityDraeton draeton) {
        this.d = draeton;
        this.inv = new InventoryBasic("container.wodblbackport.draetonUpgrades", false, 5) {
            @Override
            public void setInventorySlotContents(int slot, ItemStack s) { // setInventorySlotContents: a removed furnace drops its content
                if (!DraetonUpgrades.this.loading && slot < 4 && !DraetonUpgrades.this.d.worldObj.isRemote && (s == null || !DraetonItems.isFurnaceUpgrade(s))) {
                    DraetonUpgrades.this.dropFurnace(slot);
                }
                super.setInventorySlotContents(slot, s);
            }

            @Override
            public int getInventoryStackLimit() { return 1; } // getInventoryStackLimit
        };
        for (int i = 0; i < 4; i++) {
            this.furnaces[i] = new DraetonFurnace(draeton.worldObj);
            this.upgradeParts[i] = new DraetonPart(draeton, "upgrade_" + (i + 1), 0.5F, 0.75F, false);
        }
        this.anchorPart = new DraetonPart(draeton, "upgrade_anchor", 0.5F, 0.75F, false);
    }

    static void registerData(EntityDraeton d) {
        for (int i = 0; i < 5; i++) d.getDataWatcher().addObjectByDataType(DW_UP0 + i, 5); // addObjectByDataType: item stack
        d.getDataWatcher().addObject(DW_OPEN, Byte.valueOf((byte) 0));
        d.getDataWatcher().addObject(DW_ANCHOR, Byte.valueOf((byte) 0));
        d.getDataWatcher().addObject(DW_ANCHOR_LEN, Float.valueOf(MIN_ANCHOR));
    }

    public ItemStack get(int slot) {
        return this.d.worldObj.isRemote ? this.d.getDataWatcher().getWatchableObjectItemStack(DW_UP0 + slot) : this.inv.getStackInSlot(slot);
    }

    public boolean hasAnchor() { return this.get(4) != null && DraetonItems.isAnchorUpgrade(this.get(4)); }

    public boolean isDeployed() { return (this.d.getDataWatcher().getWatchableObjectByte(DW_ANCHOR) & 1) != 0; }

    public boolean isFixated() { return (this.d.getDataWatcher().getWatchableObjectByte(DW_ANCHOR) & 2) != 0; }

    public float anchorLength() { return this.d.getDataWatcher().getWatchableObjectFloat(DW_ANCHOR_LEN); }

    private void setAnchorState(boolean deployed, boolean fixated) {
        this.d.getDataWatcher().updateObject(DW_ANCHOR, Byte.valueOf((byte) ((deployed ? 1 : 0) | (fixated ? 2 : 0))));
    }

    // ------------------------------------------------------------------------------------------- server

    void serverTick() {
        // sync the upgrade items (identity only: the client needs them for the models and the clickable parts)
        for (int i = 0; i < 5; i++) {
            ItemStack s = this.inv.getStackInSlot(i), c = this.d.getDataWatcher().getWatchableObjectItemStack(DW_UP0 + i);
            boolean same = s == null ? c == null : c != null && c.getItem() == s.getItem() && c.getItemDamage() == s.getItemDamage();
            if (!same) this.d.getDataWatcher().updateObject(DW_UP0 + i, s == null ? null : s.copy());
        }
        for (int i = 0; i < 4; i++) {
            if (DraetonItems.isFurnaceUpgrade(this.inv.getStackInSlot(i))) this.furnaces[i].updateEntity();
        }
        this.anchorTick();
    }

    private void anchorTick() {
        if (!this.hasAnchor()) { // no anchor upgrade: nothing to simulate
            this.anchor = null;
            if (this.d.getDataWatcher().getWatchableObjectByte(DW_ANCHOR) != 0) this.setAnchorState(false, false);
            return;
        }
        boolean deployed = this.isDeployed();
        float len = this.anchorLength();
        if (!deployed) len = Math.max(MIN_ANCHOR, len - 0.1F);
        if (this.retractTicks > 0) {
            if (deployed) len = Math.max(MIN_ANCHOR, len - 0.05F);
            this.retractTicks--;
        }
        this.d.getDataWatcher().updateObject(DW_ANCHOR_LEN, Float.valueOf(len));
        double[] pp = this.d.carriagePoint(0.0D, 0.025D, 1.25D, 1);
        double px = this.d.posX + pp[0], py = this.d.posY + pp[1], pz = this.d.posZ + pp[2];
        if (this.anchor == null) {
            this.anchor = new EntityDraeton.PhysicsPart(-1);
            this.anchor.height = 0.75F;
            this.anchor.yOff = -0.3F;
            this.anchor.x = px; this.anchor.y = py; this.anchor.z = pz;
        }
        EntityDraeton.PhysicsPart a = this.anchor;
        a.prevX = a.x; a.prevY = a.y; a.prevZ = a.z;
        a.collide = deployed || len > MIN_ANCHOR + 0.1F;
        boolean fixated = deployed && a.grounded;
        if (a.grounded) {
            a.motionX *= 0.8D; a.motionZ *= 0.8D; a.motionY = 0;
        } else {
            a.motionX *= 0.98D; a.motionY *= 0.98D; a.motionZ *= 0.98D;
        }
        if (fixated) a.motionX = a.motionY = a.motionZ = 0;
        a.motionY -= 0.1D;
        a.move(this.d, a.motionX, a.motionY, a.motionZ);
        double dx = a.x - px, dy = a.y - py, dz = a.z - pz;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > len + 6) { // too far away somehow
            a.x = this.d.posX; a.y = this.d.posY; a.z = this.d.posZ;
            dist = 0;
        }
        if (dist > len && dist > 1.0E-4D) {
            double nx = dx / dist, ny = dy / dist, nz = dz / dist;
            if (fixated) { // the anchor holds the carriage (1.12: pull strength 0.05 without a puller entity)
                this.d.motionX += nx * (dist - len) * 0.05D;
                this.d.motionY += ny * (dist - len) * 0.05D;
                this.d.motionZ += nz * (dist - len) * 0.05D;
            } else {
                a.move(this.d, px + nx * len - a.x, py + ny * len - a.y, pz + nz * len - a.z);
                double radial = a.motionX * nx + a.motionY * ny + a.motionZ * nz;
                a.motionX -= nx * radial; a.motionY -= ny * radial; a.motionZ -= nz * radial;
            }
        }
        if (fixated && !this.wasFixated) {
            this.d.worldObj.playSoundEffect(a.x, a.y, a.z, "wodblbackport:draeton.anchor", 1.0F, 1.0F);
        }
        this.wasFixated = fixated;
        this.setAnchorState(deployed, fixated);
    }

    /** Server: right click on the anchor: lower or pull up. */
    void toggleAnchor() {
        if (!this.hasAnchor()) return;
        this.setAnchorState(!this.isDeployed(), false);
        if (this.isDeployed()) this.d.getDataWatcher().updateObject(DW_ANCHOR_LEN, Float.valueOf(MAX_ANCHOR));
        this.d.worldObj.playSoundEffect(this.anchorPart.posX, this.anchorPart.posY, this.anchorPart.posZ, "wodblbackport:draeton.pulley", 0.8F, 1.0F);
    }

    /** Server: the rider hits the anchor: reel it in a bit (1.12). */
    void retract() {
        if (this.retractTicks == 0) this.d.worldObj.playSoundEffect(this.anchorPart.posX, this.anchorPart.posY, this.anchorPart.posZ, "wodblbackport:draeton.pulley", 0.8F, 1.0F);
        this.retractTicks = 20;
    }

    public void openStorage(int i) {
        if (this.users[i]++ == 0) {
            double[] p = this.upgradePoint(i, 0.25F);
            this.d.worldObj.playSoundEffect(this.d.posX + p[0], this.d.posY + p[1], this.d.posZ + p[2], "random.chestopen", 0.5F, this.d.worldObj.rand.nextFloat() * 0.1F + 0.9F);
        }
        this.updateOpenMask();
    }

    public void closeStorage(int i) {
        if (this.users[i] > 0 && --this.users[i] == 0) {
            double[] p = this.upgradePoint(i, 0.25F);
            this.d.worldObj.playSoundEffect(this.d.posX + p[0], this.d.posY + p[1], this.d.posZ + p[2], "random.chestclosed", 0.5F, this.d.worldObj.rand.nextFloat() * 0.1F + 0.9F);
        }
        this.updateOpenMask();
    }

    private void updateOpenMask() {
        int m = 0;
        for (int i = 0; i < 4; i++) if (this.users[i] > 0) m |= 1 << i;
        this.d.getDataWatcher().updateObject(DW_OPEN, Byte.valueOf((byte) m));
    }

    void dropFurnace(int i) {
        double[] p = this.upgradePoint(i, 0.25F);
        for (int s = 0; s < this.furnaces[i].getSizeInventory(); s++) {
            ItemStack st = this.furnaces[i].getStackInSlot(s);
            if (st == null) continue;
            this.furnaces[i].setInventorySlotContents(s, null);
            this.d.worldObj.spawnEntityInWorld(new EntityItem(this.d.worldObj, this.d.posX + p[0], this.d.posY + p[1], this.d.posZ + p[2], st));
        }
        this.furnaces[i].furnaceBurnTime = this.furnaces[i].furnaceCookTime = 0;
    }

    void dropAll() {
        for (int i = 0; i < 4; i++) this.dropFurnace(i);
        this.loading = true;
        for (int i = 0; i < 5; i++) {
            ItemStack s = this.inv.getStackInSlot(i);
            if (s == null) continue;
            this.inv.setInventorySlotContents(i, null);
            this.d.worldObj.spawnEntityInWorld(new EntityItem(this.d.worldObj, this.d.posX, this.d.posY + 0.5D, this.d.posZ, s));
        }
        this.loading = false;
    }

    /** Server: a part was clicked. */
    boolean interact(DraetonPart part, EntityPlayer player) {
        for (int i = 0; i < 4; i++) {
            if (part != this.upgradeParts[i]) continue;
            ItemStack s = this.inv.getStackInSlot(i);
            int gui = DraetonItems.isFurnaceUpgrade(s) ? GuiHandler.DRAETON_FURNACE : DraetonItems.isStorageUpgrade(s) ? GuiHandler.DRAETON_POUCH
                    : DraetonItems.isCraftingUpgrade(s) ? GuiHandler.DRAETON_CRAFTING : -1;
            if (gui < 0) return false;
            player.swingItem();
            if (!this.d.worldObj.isRemote) player.openGui(WoDBetweenlandsBackport.instance, gui, this.d.worldObj, this.d.getEntityId(), i, 0);
            return true;
        }
        if (part == this.anchorPart && this.hasAnchor()) {
            player.swingItem();
            if (!this.d.worldObj.isRemote) this.toggleAnchor();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------- client

    void clientTick() {
        for (int i = 0; i < 4; i++) {
            this.prevOpen[i] = this.open[i];
            boolean o = (this.d.getDataWatcher().getWatchableObjectByte(DW_OPEN) & (1 << i)) != 0;
            this.open[i] = o ? Math.min(5, this.open[i] + 1) : Math.max(0, this.open[i] - 1);
        }
        this.prevAnchorX = this.anchorX; this.prevAnchorY = this.anchorY; this.prevAnchorZ = this.anchorZ;
        if (this.anchorKnown) {
            this.anchorX += (this.targetX - this.anchorX) * 0.5D;
            this.anchorY += (this.targetY - this.anchorY) * 0.5D;
            this.anchorZ += (this.targetZ - this.anchorZ) * 0.5D;
        }
        // pulley: unwinds when the anchor goes down, winds up when it is reeled in
        this.d.prevPulleyRotation = this.d.pulleyRotation;
        float len = this.anchorLength();
        if (len < this.lastLen - 0.01F) this.pulleyTicks = -1;
        else if (len > this.lastLen + 0.5F) this.pulleyTicks = 10;
        this.lastLen = len;
        if (this.pulleyTicks < 0) {
            this.pulleyTicks = Math.min(0, this.pulleyTicks + 1);
            this.d.pulleyRotation += 8.0F;
        } else if (this.pulleyTicks > 0) {
            this.pulleyTicks--;
            this.d.pulleyRotation -= 30.0F;
        }
    }

    void setAnchorTarget(double x, double y, double z) {
        this.targetX = x; this.targetY = y; this.targetZ = z;
        if (!this.anchorKnown) {
            this.anchorKnown = true;
            this.anchorX = this.prevAnchorX = x; this.anchorY = this.prevAnchorY = y; this.anchorZ = this.prevAnchorZ = z;
        }
    }

    public float openTicks(int i, float pt) { return this.prevOpen[i] + (this.open[i] - this.prevOpen[i]) * pt; }

    // ------------------------------------------------------------------------------------------- geometry, parts

    /** 1.12 getUpgradePoint (carriage space, before the carriage rotation). */
    public static double[] upgradePointRaw(int i, float offset) {
        double ox = (i == 1 || i == 3) ? -offset : offset; // rotY 180 for the right side
        switch (i) {
            default:
            case 0: return new double[]{10 / 16.0D + ox, 14 / 16.0D, 8 / 16.0D};
            case 1: return new double[]{-10 / 16.0D + ox, 14 / 16.0D, 8 / 16.0D};
            case 2: return new double[]{10 / 16.0D + ox, 14 / 16.0D, -8 / 16.0D};
            case 3: return new double[]{-10 / 16.0D + ox, 14 / 16.0D, -8 / 16.0D};
            case 4: return new double[]{0, 22 / 16.0D, 14 / 16.0D};
        }
    }

    public static float upgradeRotY(int i) { return (i == 1 || i == 3) ? 180.0F : 0.0F; }

    /** Rotated with the carriage, relative to the entity position. */
    public double[] upgradePoint(int i, float offset) {
        double[] p = upgradePointRaw(i, offset);
        return this.d.carriagePoint(p[0], p[1], p[2], 1);
    }

    void placeParts() {
        for (int i = 0; i < 4; i++) {
            DraetonPart part = this.upgradeParts[i];
            part.enabled = this.get(i) != null;
            double[] p = this.upgradePoint(i, 0.25F);
            part.place(this.d.posX + p[0], this.d.posY + p[1] - part.height + 0.05D, this.d.posZ + p[2]);
        }
        this.anchorPart.enabled = this.hasAnchor();
        double[] a = this.d.carriagePoint(0.0D, 0.525D, 0.975D, 1);
        this.anchorPart.place(this.d.posX + a[0], this.d.posY + a[1] - this.anchorPart.height / 2, this.d.posZ + a[2]);
    }

    // ------------------------------------------------------------------------------------------- save

    void write(NBTTagCompound nbt) {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < 5; i++) {
            ItemStack s = this.inv.getStackInSlot(i);
            if (s == null) continue;
            NBTTagCompound t = new NBTTagCompound();
            t.setByte("Slot", (byte) i);
            s.writeToNBT(t);
            l.appendTag(t);
        }
        nbt.setTag("Upgrades", l);
        NBTTagList f = new NBTTagList();
        for (int i = 0; i < 4; i++) {
            NBTTagCompound t = new NBTTagCompound();
            this.furnaces[i].writeToNBT(t); // writeToNBT
            f.appendTag(t);
        }
        nbt.setTag("Furnaces", f);
        nbt.setBoolean("AnchorDeployed", this.isDeployed());
        nbt.setFloat("AnchorLength", this.anchorLength());
        if (this.anchor != null) {
            nbt.setDouble("AnchorX", this.anchor.x);
            nbt.setDouble("AnchorY", this.anchor.y);
            nbt.setDouble("AnchorZ", this.anchor.z);
        }
    }

    void read(NBTTagCompound nbt) {
        this.loading = true;
        for (int i = 0; i < 5; i++) this.inv.setInventorySlotContents(i, null);
        NBTTagList l = nbt.getTagList("Upgrades", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int slot = t.getByte("Slot") & 255;
            if (slot < 5) this.inv.setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(t));
        }
        this.loading = false;
        NBTTagList f = nbt.getTagList("Furnaces", 10);
        for (int i = 0; i < Math.min(4, f.tagCount()); i++) this.furnaces[i].readFromNBT(f.getCompoundTagAt(i)); // readFromNBT
        this.setAnchorState(nbt.getBoolean("AnchorDeployed"), false);
        this.d.getDataWatcher().updateObject(DW_ANCHOR_LEN, Float.valueOf(Math.max(MIN_ANCHOR, nbt.getFloat("AnchorLength"))));
        if (nbt.hasKey("AnchorX")) {
            this.anchor = new EntityDraeton.PhysicsPart(-1);
            this.anchor.height = 0.75F;
            this.anchor.yOff = -0.3F;
            this.anchor.x = this.anchor.prevX = nbt.getDouble("AnchorX");
            this.anchor.y = this.anchor.prevY = nbt.getDouble("AnchorY");
            this.anchor.z = this.anchor.prevZ = nbt.getDouble("AnchorZ");
        }
    }

    static boolean isPlayerNear(Entity d, EntityPlayer p) { return !d.isDead && d.getDistanceSqToEntity(p) <= 64.0D; }
}
