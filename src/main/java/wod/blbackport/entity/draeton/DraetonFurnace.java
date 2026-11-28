package wod.blbackport.entity.draeton;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.world.World;
import thebetweenlands.tileentities.TileEntityBLFurnace;

/**
 * 1.12 TileEntityDraetonFurnace: the BL 1.7.10 sulfur furnace (slots: 0 input, 1 fuel, 2 output, 3 limestone flux) living
 * on the Draeton. Its own updateEntity is not used: it sets the furnace block at the tile's coordinates when the fire
 * changes; this is the same logic without that. Saved by the carriage, ticked by it on the server.
 */
public class DraetonFurnace extends TileEntityBLFurnace {

    public DraetonFurnace(World world) {
        super();
        this.setWorldObj(world); // setWorldObj
    }

    @Override
    public void updateEntity() { // updateEntity
        boolean wasBurning = this.furnaceBurnTime > 0;
        if (this.furnaceBurnTime > 0) --this.furnaceBurnTime;
        if (this.worldObj == null || this.worldObj.isRemote) return;
        ItemStack input = this.getStackInSlot(0), fuel = this.getStackInSlot(1);
        if (this.furnaceBurnTime != 0 || (fuel != null && input != null)) {
            if (this.furnaceBurnTime == 0 && this.canSmeltHere()) {
                this.currentItemBurnTime = this.furnaceBurnTime = getItemBurnTime(fuel);
                if (this.furnaceBurnTime > 0 && fuel != null) {
                    --fuel.stackSize;
                    if (fuel.stackSize == 0) this.setInventorySlotContents(1, fuel.getItem().getContainerItem(fuel));
                }
            }
            if (this.isBurning() && this.canSmeltHere()) {
                if (++this.furnaceCookTime == 200) {
                    this.furnaceCookTime = 0;
                    this.smeltItem();
                }
            } else {
                this.furnaceCookTime = 0;
            }
        }
        if (wasBurning != this.furnaceBurnTime > 0) { /* no block to light up on a Draeton */ }
    }

    /** TileEntityBLFurnace.canSmelt (private there). */
    private boolean canSmeltHere() {
        ItemStack input = this.getStackInSlot(0);
        if (input == null) return false;
        ItemStack result = FurnaceRecipes.smelting().getSmeltingResult(input); // getSmeltingResult
        if (result == null) return false;
        ItemStack out = this.getStackInSlot(2);
        if (out == null) return true;
        if (!out.isItemEqual(result)) return false; // isItemEqual
        int n = out.stackSize + result.stackSize;
        return n <= this.getInventoryStackLimit() && n <= out.getMaxStackSize();
    }

    @Override
    public void markDirty() {} // markDirty: saved with the Draeton, no block here

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) { return true; } // isUseableByPlayer: the container checks the Draeton
}
