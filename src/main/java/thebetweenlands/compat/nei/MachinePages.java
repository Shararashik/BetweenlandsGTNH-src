package thebetweenlands.compat.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.util.WeightedRandom;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.herblore.aspects.Aspect;
import thebetweenlands.herblore.aspects.AspectManager;
import thebetweenlands.herblore.aspects.AspectRegistry;
import thebetweenlands.herblore.aspects.IAspectType;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.ICorrodible;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;
import thebetweenlands.items.misc.ItemSpawnEggs;
import thebetweenlands.recipes.misc.AnimatorRecipe;
import thebetweenlands.recipes.misc.CompostRecipe;
import thebetweenlands.recipes.misc.DruidAltarRecipe;
import thebetweenlands.recipes.misc.PestleAndMortarRecipe;
import thebetweenlands.recipes.purifier.PurifierRecipe;
import thebetweenlands.recipes.purifier.PurifierRecipeStandard;
import thebetweenlands.tileentities.TileEntityCompostBin;
import thebetweenlands.tileentities.TileEntityDruidAltar;
import thebetweenlands.utils.CorrodibleItemHelper;
import thebetweenlands.utils.WeightedRandomItem;

/** The pages of the machines. */
final class MachinePages {
	private static final String GUI = "thebetweenlands:textures/gui/";

	private MachinePages() { }

	private static ItemStack generic(EnumItemGeneric item) {
		return ItemGeneric.createStack(item);
	}

	/** Every kind of an item that the creative tabs show. */
	static List<ItemStack> kinds(Item item) {
		List<ItemStack> list = new ArrayList<ItemStack>();
		try {
			item.getSubItems(item, item.getCreativeTab(), list);
		} catch(RuntimeException e) { // items of other mods may not expect the question
			list.clear();
		}
		if(list.isEmpty()) list.add(new ItemStack(item));
		return list;
	}

	public static class Mortar extends BLRecipePage {
		@Override String key() { return "mortar"; }
		@Override int height() { return 90; }
		@Override int textY() { return 79; }
		@Override Rectangle arrow() { return new Rectangle(40, 65, 84, 8); }
		@Override public String getGuiTexture() { return GUI + "pestleAndMortar.png"; }

		@Override
		List<Recipe> all() {
			List<Recipe> list = new ArrayList<Recipe>();
			for(PestleAndMortarRecipe r : PestleAndMortarRecipe.getRecipeList()) {
				if(r.getInputs() == null || r.getOutput() == null) continue;
				list.add(new Recipe().in(30, 33, r.getInputs()).out(118, 33, r.getOutput())
						.other(74, 33, new ItemStack(BLItemRegistry.pestle)).other(74, 5, new ItemStack(BLItemRegistry.lifeCrystal))
						.text("mortar.how", time(84)));
			}
			return list;
		}

		@Override
		void drawMachine() {
			draw(0, 0, 5, 3, 166, 76);
			draw(40, 66, 0, 166, this.progress(84, 84), 6);
		}
	}

	public static class Purifier extends BLRecipePage {
		@Override String key() { return "purifier"; }
		@Override int height() { return 86; }
		@Override int textY() { return 66; }
		@Override Rectangle arrow() { return new Rectangle(79, 24, 24, 16); }
		@Override public String getGuiTexture() { return GUI + "purifier.png"; }

		private static Recipe recipe(ItemStack[] in, ItemStack[] out) {
			return new Recipe().in(56, 4, in).out(116, 24, out).other(56, 44, generic(EnumItemGeneric.SULFUR)).text("purifier.how", time(432));
		}

		@Override
		List<Recipe> all() {
			List<Recipe> list = new ArrayList<Recipe>();
			for(PurifierRecipe r : PurifierRecipe.getRecipeList()) {
				if(!(r instanceof PurifierRecipeStandard)) continue;
				ItemStack in = r.getInput(null), out = r.getOutput(null);
				if(in != null && out != null) list.add(recipe(new ItemStack[] { in }, new ItemStack[] { out }));
			}
			// the two built-in rules: corroded gear and filled vials
			List<ItemStack> rusty = new ArrayList<ItemStack>(), clean = new ArrayList<ItemStack>();
			for(Object o : Item.itemRegistry) {
				if(!(o instanceof ICorrodible)) continue;
				for(ItemStack s : kinds((Item) o)) {
					ItemStack bad = s.copy();
					CorrodibleItemHelper.setCorrosion(bad, CorrodibleItemHelper.MAX_CORROSION);
					rusty.add(bad);
					clean.add(PurifierRecipe.getRecipeOutput(bad));
				}
			}
			if(!rusty.isEmpty()) list.add(recipe(array(rusty), array(clean)).text("purifier.corrosion"));
			for(int meta = 0; meta < 2; meta++) {
				List<ItemStack> full = new ArrayList<ItemStack>();
				for(IAspectType type : AspectRegistry.ASPECT_TYPES) full.add(vial(meta, type, 4.0F));
				if(!full.isEmpty()) list.add(recipe(array(full), new ItemStack[] { PurifierRecipe.getRecipeOutput(full.get(0)) }).text("purifier.vial"));
			}
			return list;
		}

		@Override
		void drawMachine() {
			draw(0, 0, 5, 10, 166, 64);
			draw(29, 2, 176, 14, 11, 60);
			draw(57, 26, 176, 0, 12, 14);
			draw(79, 24, 176, 74, this.progress(24, 100), 16);
		}
	}

	public static class Altar extends BLRecipePage {
		@Override String key() { return "druidAltar"; }
		@Override int height() { return 92; }
		@Override int textY() { return 82; }
		@Override Rectangle arrow() { return new Rectangle(48, 24, 20, 32); }
		@Override public String getGuiTexture() { return GUI + "guiDruidAltar.png"; }

		@Override
		List<Recipe> all() {
			List<Recipe> list = new ArrayList<Recipe>();
			for(DruidAltarRecipe r : DruidAltarRecipe.druidAltarRecipes) {
				list.add(new Recipe().in(48, 4, r.input1).in(104, 4, r.input2).in(48, 60, r.input3).in(104, 60, r.input4)
						.out(76, 32, r.output).text("druidAltar.how", time(TileEntityDruidAltar.CRAFTING_TIME)));
			}
			return list;
		}

		@Override
		void drawMachine() {
			draw(0, 0, 5, 3, 166, 78);
		}
	}

	public static class Animator extends BLRecipePage {
		@Override String key() { return "animator"; }
		@Override int height() { return 96; }
		@Override int textY() { return 76; }
		@Override Rectangle arrow() { return new Rectangle(118, 24, 20, 14); }
		@Override public String getGuiTexture() { return GUI + "animator.png"; }

		private static Recipe recipe(AnimatorRecipe r) {
			ItemStack sulfur = generic(EnumItemGeneric.SULFUR);
			sulfur.stackSize = r.requiredFuel;
			return new Recipe().in(59, 19, r.input).other(14, 53, new ItemStack(BLItemRegistry.lifeCrystal)).other(104, 53, sulfur);
		}

		private static Recipe how(Recipe page, AnimatorRecipe r) {
			return page.text("animator.how", r.requiredLife, 128, time(r.requiredFuel * 42));
		}

		@Override
		List<Recipe> all() {
			List<Recipe> list = new ArrayList<Recipe>();
			for(AnimatorRecipe r : AnimatorRecipe.getRecipes()) {
				if(r.input == null || r.input.getItem() == BLItemRegistry.testItem) continue;
				WeightedRandomItem[] loot = r.getRandomResults();
				if(loot != null) {
					int total = 0;
					for(WeightedRandom.Item i : loot) total += i.itemWeight;
					for(WeightedRandomItem i : loot) {
						list.add(how(recipe(r).out(141, 19, i.getStack()).text("animator.chance", String.format("%.1f", i.itemWeight * 100.0F / total)), r));
					}
				} else if(r.getResult() != null) {
					list.add(how(recipe(r).out(141, 19, r.getResult()), r));
				} else {
					Class<? extends Entity> mob = r.getSpawnEntityClass();
					Recipe page = recipe(r);
					ItemStack egg = mob == null ? null : ItemSpawnEggs.getEgg(mob);
					if(egg != null) page.other(141, 19, egg); // only a picture: the egg is not made here
					if(mob != null) page.text("animator.mob", StatCollector.translateToLocal("entity." + EntityList.classToStringMapping.get(mob) + ".name"));
					list.add(how(page, r));
				}
			}
			return list;
		}

		@Override
		void drawMachine() {
			draw(0, 0, 20, 4, 130, 71);
			draw(19, 4, 175, 2, 6, 42);
			draw(109, 4, 175, 2, 6, 42);
			draw(140, 18, 6, 81, 18, 18); // a slot of the inventory for the result
		}
	}

	public static class Compost extends BLRecipePage {
		@Override String key() { return "compost"; }
		@Override int height() { return 54; }
		@Override int textY() { return 25; }
		@Override Rectangle arrow() { return new Rectangle(92, 3, 24, 18); }
		@Override public String getGuiTexture() { return "textures/gui/container/furnace.png"; }

		@Override
		List<Recipe> all() {
			List<Recipe> list = new ArrayList<Recipe>();
			for(CompostRecipe r : CompostRecipe.compostRecipes) {
				if(r.compostItem == null || r.compostItem == BLItemRegistry.testItem) continue;
				list.add(new Recipe().in(38, 4, new ItemStack(r.compostItem, 1, r.itemDamage)).other(66, 4, new ItemStack(BLBlockRegistry.compostBin))
						.out(122, 4, generic(EnumItemGeneric.COMPOST))
						.text("compost.amount", r.compostAmount, TileEntityCompostBin.COMPOST_PER_ITEM).text("compost.how", time(r.compostTime)));
			}
			return list;
		}

		@Override
		void drawMachine() {
			draw(37, 3, 55, 16, 18, 18);
			draw(121, 3, 55, 16, 18, 18);
			draw(91, 4, 79, 35, 24, 16);
			draw(91, 4, 176, 14, this.progress(24, 100), 16);
		}
	}

	static ItemStack vial(int meta, IAspectType type, float amount) {
		return AspectManager.addDynamicAspects(new ItemStack(BLItemRegistry.aspectVial, 1, meta), new Aspect(type, amount));
	}

	static ItemStack[] array(List<ItemStack> list) {
		return list.toArray(new ItemStack[list.size()]);
	}
}
