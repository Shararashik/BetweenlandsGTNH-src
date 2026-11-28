package wod.blbackport;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import wod.blbackport.block.Censer;
import wod.blbackport.entity.draeton.DraetonContainers;
import wod.blbackport.entity.draeton.EntityDraeton;

/** GUIs of the submod (0.109: the censer; 0.116: the Draeton, x = the entity id). */
public class GuiHandler implements IGuiHandler {

    public static final int CENSER = 0, DRAETON = 1, DRAETON_BURNER = 2, DRAETON_FURNACE = 3, DRAETON_POUCH = 4, DRAETON_CRAFTING = 5, SIMULACRUM = 6;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) {
        if (id == CENSER) {
            TileEntity te = w.getTileEntity(x, y, z);
            return te instanceof Censer.Tile ? new Censer.Container(p.inventory, (Censer.Tile) te) : null;
        }
        if (id == SIMULACRUM) {
            TileEntity te = w.getTileEntity(x, y, z);
            return te instanceof wod.blbackport.block.OfferingTable.Tile ? new wod.blbackport.block.Simulacrum.Container(p.inventory, (wod.blbackport.block.OfferingTable.Tile) te) : null;
        }
        Entity e = w.getEntityByID(x);
        if (!(e instanceof EntityDraeton)) return null;
        if (id == DRAETON) return new DraetonContainers.Pullers(p.inventory, (EntityDraeton) e);
        if (id == DRAETON_BURNER) return new DraetonContainers.Burner(p.inventory, (EntityDraeton) e);
        if (y < 0 || y > 3) return null;
        if (id == DRAETON_FURNACE) return new DraetonContainers.Furnace(p, (EntityDraeton) e, y);
        if (id == DRAETON_POUCH) return DraetonContainers.Pouch.create(p, (EntityDraeton) e, y);
        if (id == DRAETON_CRAFTING) return new DraetonContainers.Crafting(p, (EntityDraeton) e, y);
        return null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer p, World w, int x, int y, int z) {
        if (id == CENSER) {
            TileEntity te = w.getTileEntity(x, y, z);
            return te instanceof Censer.Tile ? new wod.blbackport.client.gui.GuiCenser(p.inventory, (Censer.Tile) te) : null;
        }
        if (id == SIMULACRUM) {
            TileEntity te = w.getTileEntity(x, y, z);
            return te instanceof wod.blbackport.block.OfferingTable.Tile ? new wod.blbackport.client.gui.GuiSimulacrum(p.inventory, (wod.blbackport.block.OfferingTable.Tile) te) : null;
        }
        Entity e = w.getEntityByID(x);
        if (!(e instanceof EntityDraeton)) return null;
        if (id == DRAETON) return new wod.blbackport.client.gui.GuiDraeton.Pullers(p.inventory, (EntityDraeton) e);
        if (id == DRAETON_BURNER) return new wod.blbackport.client.gui.GuiDraeton.Burner(p.inventory, (EntityDraeton) e);
        if (y < 0 || y > 3) return null;
        EntityDraeton d = (EntityDraeton) e;
        if (id == DRAETON_FURNACE) return new thebetweenlands.inventory.gui.GuiBLFurnace(p.inventory, d.up.furnaces[y]);
        if (id == DRAETON_POUCH) {
            DraetonContainers.Pouch c = DraetonContainers.Pouch.create(p, d, y);
            return c == null ? null : new thebetweenlands.inventory.gui.GuiLurkerSkinPouch(c);
        }
        if (id == DRAETON_CRAFTING) return new net.minecraft.client.gui.inventory.GuiCrafting(p.inventory, w, 0, 0, 0);
        return null;
    }
}
