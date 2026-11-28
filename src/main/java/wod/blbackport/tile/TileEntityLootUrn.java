package wod.blbackport.tile;

import java.util.Random;
import net.minecraft.nbt.NBTTagCompound;
import thebetweenlands.tileentities.TileEntityBasicInventory;
import thebetweenlands.world.loot.LootTables;
import thebetweenlands.world.loot.LootUtil;

/**
 * 1.12 TileEntityLootUrn: three slots, like the 1.7.10 loot pots (TileEntityLootPot1). The ruins fill it when they are
 * generated; an urn that never got loot (placed from the creative tab) rolls the 1.7.10 pot loot when it is broken.
 */
public class TileEntityLootUrn extends TileEntityBasicInventory {

    private boolean lootRolled;

    public TileEntityLootUrn() {
        super(3, "container.lootUrn");
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    /** Ruins loot (or items put in by a player): nothing more is rolled on breaking. */
    public void markLootRolled() {
        this.lootRolled = true;
    }

    /** Called before the contents are dropped. */
    public void rollLootIfNeeded(Random rand) {
        if (this.lootRolled) return;
        this.lootRolled = true;
        LootUtil.generateLoot(this, rand, LootTables.COMMON_POT_LOOT, 1, 3);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) { // readFromNBT
        super.readFromNBT(nbt);
        if (nbt.hasKey("LootRolled")) {
            this.lootRolled = nbt.getBoolean("LootRolled");
        } else { // 0.7 urns: filled ones came from the ruins
            for (int i = 0; i < this.inventory.length; i++) if (this.inventory[i] != null) this.lootRolled = true;
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) { // writeToNBT
        super.writeToNBT(nbt);
        nbt.setBoolean("LootRolled", this.lootRolled);
    }
}
