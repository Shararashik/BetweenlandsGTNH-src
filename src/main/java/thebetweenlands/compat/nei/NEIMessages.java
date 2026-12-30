package thebetweenlands.compat.nei;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInterModComms;
import net.minecraft.nbt.NBTTagCompound;
import thebetweenlands.lib.ModInfo;

/**
 * Tabs, page sizes and machines beside the pages ("catalysts"): only the GTNH version of NEI has them and it takes them
 * as messages during init. No NEI class is used here, the original NEI ignores the messages.
 */
public final class NEIMessages {
	private NEIMessages() { }

	public static void send() {
		if(!Loader.isModLoaded("NotEnoughItems")) return;
		page("mortar", "pestleAndMortar", 90);
		page("purifier", "purifier", 86);
		page("druidAltar", "druidAltar", 92);
		page("animator", "animator", 96);
		page("compost", "compostBin", 54);
		page("crafting", "weedwoodCraftingTable", 90);
		catalyst("crafting", "weedwoodCraftingTable");
		for(String furnace : new String[] { "furnaceBL", "dualFurnaceBL" }) {
			catalyst("smelting", furnace);
			catalyst("fuel", furnace);
		}
	}

	private static void page(String key, String block, int height) {
		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setString("handler", ModInfo.ID + "." + key);
		nbt.setString("modName", ModInfo.NAME);
		nbt.setString("modId", ModInfo.ID);
		nbt.setBoolean("modRequired", true);
		nbt.setString("itemName", ModInfo.ID + ":" + block);
		nbt.setInteger("handlerHeight", height);
		nbt.setInteger("handlerWidth", 166);
		nbt.setInteger("maxRecipesPerPage", 6);
		nbt.setBoolean("multipleWidgetsAllowed", true);
		FMLInterModComms.sendMessage("NotEnoughItems", "registerHandlerInfo", nbt);
		catalyst(ModInfo.ID + "." + key, block);
	}

	private static void catalyst(String handler, String block) {
		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setString("handlerID", handler);
		nbt.setString("itemName", ModInfo.ID + ":" + block);
		nbt.setInteger("priority", 0);
		FMLInterModComms.sendMessage("NotEnoughItems", "registerCatalystInfo", nbt);
	}
}
