package thebetweenlands.compat.nei;

import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.recipe.DefaultOverlayHandler;
import codechicken.nei.recipe.TemplateRecipeHandler.RecipeTransferRect;
import codechicken.nei.recipe.TemplateRecipeHandler.RecipeTransferRectHandler;
import net.minecraft.client.gui.inventory.GuiContainer;
import thebetweenlands.inventory.gui.GuiAnimator;
import thebetweenlands.inventory.gui.GuiBLCrafting;
import thebetweenlands.inventory.gui.GuiBLDualFurnace;
import thebetweenlands.inventory.gui.GuiBLFurnace;
import thebetweenlands.inventory.gui.GuiDruidAltar;
import thebetweenlands.inventory.gui.GuiPestleAndMortar;
import thebetweenlands.inventory.gui.GuiPurifier;
import thebetweenlands.lib.ModInfo;

/** NEI finds this class by its name (NEI...Config) and loads it itself: nothing here is touched on a server or without NEI. */
public final class NEIBetweenlandsConfig implements IConfigureNEI {
	@Override
	public void loadConfig() {
		for(BLRecipePage page : new BLRecipePage[] { new MachinePages.Mortar(), new MachinePages.Purifier(), new MachinePages.Altar(),
				new MachinePages.Animator(), new MachinePages.Compost(), new SpecialCraftingPage() }) {
			API.registerRecipeHandler(page);
			API.registerUsageHandler(page);
		}

		// where a click in the machine's own window opens its recipes, in coordinates of the window
		click(GuiPestleAndMortar.class, 45, 68, 84, 8, BLRecipePage.id("mortar"));
		click(GuiPurifier.class, 84, 34, 24, 16, BLRecipePage.id("purifier"));
		click(GuiDruidAltar.class, 53, 27, 20, 32, BLRecipePage.id("druidAltar"));
		click(GuiAnimator.class, 52, 61, 30, 8, BLRecipePage.id("animator"));
		click(GuiAnimator.class, 92, 61, 30, 8, BLRecipePage.id("animator"));
		click(GuiBLFurnace.class, 79, 34, 24, 16, "smelting");
		click(GuiBLFurnace.class, 56, 36, 14, 14, "fuel");
		for(int y : new int[] { 0, 71 }) {
			click(GuiBLDualFurnace.class, 79, 38 + y, 24, 16, "smelting");
			click(GuiBLDualFurnace.class, 56, 40 + y, 14, 14, "fuel");
		}
		click(GuiBLCrafting.class, 89, 34, 24, 18, "crafting");

		// the "?" and "+" buttons of the crafting and furnace pages; the slots are where the vanilla windows have them
		API.registerGuiOverlay(GuiBLCrafting.class, "crafting");
		API.registerGuiOverlayHandler(GuiBLCrafting.class, new DefaultOverlayHandler(), "crafting");
		API.registerGuiOverlay(GuiBLFurnace.class, "smelting");
	}

	/** NEI counts from a point 5, 11 inside the window. */
	private static void click(Class<? extends GuiContainer> gui, int x, int y, int width, int height, String recipes) {
		RecipeTransferRectHandler.registerRectsToGuis(Arrays.<Class<? extends GuiContainer>> asList(gui),
				Collections.singletonList(new RecipeTransferRect(new Rectangle(x - 5, y - 11, width, height), recipes)));
	}

	@Override
	public String getName() {
		return ModInfo.NAME;
	}

	@Override
	public String getVersion() {
		return ModInfo.VERSION;
	}
}
