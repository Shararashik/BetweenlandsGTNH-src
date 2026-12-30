package thebetweenlands.compat.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import thebetweenlands.gemcircle.CircleGem;
import thebetweenlands.herblore.aspects.Aspect;
import thebetweenlands.herblore.aspects.AspectManager;
import thebetweenlands.herblore.aspects.AspectRegistry;
import thebetweenlands.herblore.aspects.IAspectType;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.ICorrodible;
import thebetweenlands.items.equipment.ItemAmulet;
import thebetweenlands.items.misc.ItemGem;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;
import thebetweenlands.utils.CorrodibleItemHelper;

/** Crafting table recipes of the mod that are code (IRecipe) and that NEI's own crafting pages therefore cannot show. */
public class SpecialCraftingPage extends BLRecipePage {
	/** Middle of the grid first, then around it. */
	private static final int[] ORDER = { 4, 0, 1, 2, 3, 5, 6, 7, 8 };

	@Override String key() { return "crafting"; }
	@Override int height() { return 90; }
	@Override int textY() { return 63; }
	@Override Rectangle arrow() { return new Rectangle(84, 23, 24, 18); }
	@Override public String getGuiTexture() { return "textures/gui/container/crafting_table.png"; }

	@Override
	void drawMachine() {
		draw(0, 0, 5, 11, 166, 62);
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results) {
		// the arrow of a crafting table lists these too
		if("crafting".equals(outputId)) super.loadCraftingRecipes(id(this.key()));
		else super.loadCraftingRecipes(outputId, results);
	}

	/** Gear with a gem or a coating is the same item as without: only ask for it if the stack really has one. */
	@Override
	List<Recipe> making(ItemStack result) {
		List<Recipe> found = new ArrayList<Recipe>();
		for(Recipe r : super.making(result)) {
			ItemStack shown = r.out.stacks[0];
			CircleGem gem = CircleGem.getGem(shown);
			if(gem != CircleGem.NONE && CircleGem.getGem(result) != gem) continue;
			if(CorrodibleItemHelper.getCoating(shown) > 0 && CorrodibleItemHelper.getCoating(result) <= 0) continue;
			found.add(r);
		}
		return found;
	}

	private static Recipe grid(ItemStack[] out, ItemStack[]... in) {
		Recipe r = new Recipe().out(119, 24, out);
		for(int i = 0; i < in.length; i++) r.in(25 + 18 * (ORDER[i] % 3), 6 + 18 * (ORDER[i] / 3), in[i]);
		return r;
	}

	private static ItemStack[] one(ItemStack stack) {
		return new ItemStack[] { stack };
	}

	private static ItemStack[] generic(EnumItemGeneric item) {
		return one(ItemGeneric.createStack(item));
	}

	/** The thing in the middle and eight of another around it. */
	private static ItemStack[][] around(ItemStack[] middle, ItemStack[] other) {
		ItemStack[][] in = new ItemStack[9][];
		in[0] = middle;
		for(int i = 1; i < 9; i++) in[i] = other;
		return in;
	}

	@Override
	List<Recipe> all() {
		List<Recipe> list = new ArrayList<Recipe>();
		for(int meta = 0; meta < 5; meta++) {
			list.add(grid(one(new ItemStack(BLItemRegistry.lurkerSkinPouch, 1, meta + 1)),
					around(one(new ItemStack(BLItemRegistry.lurkerSkinPouch, 1, meta)), generic(EnumItemGeneric.LURKER_SKIN))).text("crafting.pouch"));
		}
		for(Item book : new Item[] { BLItemRegistry.manualGuideBook, BLItemRegistry.manualHL }) {
			list.add(grid(one(new ItemStack(book, 2)), one(new ItemStack(book)), one(new ItemStack(Items.book))).text("crafting.bookCopy"));
		}
		list.add(grid(one(new ItemStack(BLItemRegistry.manualHL, 2)), one(new ItemStack(BLItemRegistry.manualHL)), one(new ItemStack(BLItemRegistry.manualHL)))
				.text("crafting.bookMerge"));

		List<ItemGem> gems = new ArrayList<ItemGem>();
		List<ItemStack> gear = new ArrayList<ItemStack>(), corrodible = new ArrayList<ItemStack>(), coated = new ArrayList<ItemStack>();
		for(Object o : Item.itemRegistry) {
			Item item = (Item) o;
			if(item instanceof ItemGem) gems.add((ItemGem) item);
			if(CircleGem.isApplicable(new ItemStack(item))) gear.add(new ItemStack(item));
			if(item instanceof ICorrodible) {
				ItemStack s = new ItemStack(item);
				corrodible.add(s);
				s = s.copy();
				CorrodibleItemHelper.setCoating(s, 600);
				coated.add(s);
			}
		}
		for(ItemGem gem : gems) {
			list.add(grid(one(ItemAmulet.createStack(gem.getCircleGem())), one(new ItemStack(gem)), one(ItemAmulet.createStack(CircleGem.NONE))));
			if(gear.isEmpty()) continue;
			List<ItemStack> set = new ArrayList<ItemStack>();
			for(ItemStack s : gear) {
				s = s.copy();
				CircleGem.setGem(s, gem.getCircleGem());
				set.add(s);
			}
			list.add(grid(MachinePages.array(set), MachinePages.array(gear), one(new ItemStack(gem))).text("crafting.gem"));
		}
		if(!corrodible.isEmpty()) {
			list.add(grid(MachinePages.array(coated), around(MachinePages.array(corrodible), generic(EnumItemGeneric.SCABYST))).text("crafting.coating"));
		}

		for(int meta = 0; meta < 2; meta++) {
			List<ItemStack> full = new ArrayList<ItemStack>();
			for(IAspectType type : AspectRegistry.ASPECT_TYPES) full.add(MachinePages.vial(meta, type, 4.0F));
			if(!full.isEmpty()) {
				list.add(grid(one(new ItemStack(BLItemRegistry.dentrothystVial, 1, meta == 1 ? 2 : 0)), MachinePages.array(full)).text("crafting.vial"));
			}
		}
		List<ItemStack> fruit = new ArrayList<ItemStack>(), seeds = new ArrayList<ItemStack>();
		for(IAspectType type : AspectRegistry.ASPECT_TYPES) {
			fruit.add(AspectManager.addDynamicAspects(ItemGeneric.createStack(EnumItemGeneric.ASPECTRUS_FRUIT), new Aspect(type, 4.0F)));
			seeds.add(AspectManager.addDynamicAspects(new ItemStack(BLItemRegistry.aspectrusCropSeed), new Aspect(type, 4.0F)));
		}
		if(!fruit.isEmpty()) list.add(grid(MachinePages.array(seeds), MachinePages.array(fruit)).text("crafting.seeds"));

		list.add(grid(one(new ItemStack(BLItemRegistry.rubberBootsImproved)), one(new ItemStack(BLItemRegistry.rubberBoots)),
				vials(AspectRegistry.BYRGINAZ)).text("crafting.aspect", AspectRegistry.BYRGINAZ.getName(), "0.2"));
		list.add(grid(one(new ItemStack(BLItemRegistry.summonMummy)), vials(AspectRegistry.ARMANIIS), one(new ItemStack(BLItemRegistry.shimmerStone)),
				generic(EnumItemGeneric.SLUDGE_BALL), generic(EnumItemGeneric.TAR_BEAST_HEART_ANIMATED)).text("crafting.aspect", AspectRegistry.ARMANIIS.getName(), "1"));

		int max = BLItemRegistry.lifeCrystal.getMaxDamage();
		list.add(grid(one(new ItemStack(BLItemRegistry.lifeCrystal, 1, max - (int) Math.ceil(max / 8.0D))), one(new ItemStack(BLItemRegistry.lifeCrystal, 1, max)),
				one(new ItemStack(BLItemRegistry.wightsHeart))).text("crafting.lifeCrystal"));
		return list;
	}

	private static ItemStack[] vials(IAspectType type) {
		return new ItemStack[] { MachinePages.vial(0, type, 4.0F), MachinePages.vial(1, type, 4.0F) };
	}
}
