package thebetweenlands.compat.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/**
 * Common part of the NEI pages of The Betweenlands. A page only lists its recipes, always from the live lists of the
 * mod, so recipes that other mods or scripts add or remove are right. Only API that the original NotEnoughItems has too
 * is called here; what only the GTNH version knows goes through messages (NEIMessages).
 */
public abstract class BLRecipePage extends TemplateRecipeHandler {
	static final int TEXT_COLOR = 0x404040;
	private static final int LINE = 9;

	/** One recipe as plain data. */
	static final class Recipe {
		final List<Slot> in = new ArrayList<Slot>();
		final List<Slot> other = new ArrayList<Slot>();
		Slot out;
		final List<String> text = new ArrayList<String>();

		Recipe in(int x, int y, ItemStack... stacks) {
			this.in.add(new Slot(x, y, stacks));
			return this;
		}

		Recipe other(int x, int y, ItemStack... stacks) {
			this.other.add(new Slot(x, y, stacks));
			return this;
		}

		Recipe out(int x, int y, ItemStack... stacks) {
			this.out = new Slot(x, y, stacks);
			return this;
		}

		Recipe text(String key, Object... args) {
			this.text.add(StatCollector.translateToLocalFormatted("nei.thebetweenlands." + key, args));
			return this;
		}
	}

	/** Several stacks take turns; slots with the same number of stacks turn together. */
	static final class Slot {
		final int x, y;
		final ItemStack[] stacks;

		Slot(int x, int y, ItemStack[] stacks) {
			this.x = x;
			this.y = y;
			this.stacks = stacks;
		}

		boolean has(ItemStack stack) {
			for(ItemStack s : this.stacks) {
				if(NEIServerUtils.areStacksSameTypeCrafting(s, stack)) return true;
			}
			return false;
		}
	}

	/** Last part of the page's id and of its lang keys. */
	abstract String key();

	abstract List<Recipe> all();

	/** Height of one recipe including its text. */
	abstract int height();

	/** Where the text starts. */
	abstract int textY();

	/** Area of the page that opens all recipes of this kind. */
	abstract Rectangle arrow();

	/** The background: a part of the machine's window. */
	abstract void drawMachine();

	List<Recipe> making(ItemStack result) {
		List<Recipe> found = new ArrayList<Recipe>();
		for(Recipe r : this.all()) if(r.out != null && r.out.has(result)) found.add(r);
		return found;
	}

	List<Recipe> using(ItemStack used) {
		List<Recipe> found = new ArrayList<Recipe>();
		for(Recipe r : this.all()) {
			for(Slot s : r.in) {
				if(s.has(used)) {
					found.add(r);
					break;
				}
			}
		}
		return found;
	}

	static String id(String key) {
		return "thebetweenlands." + key;
	}

	/** Seconds or minutes for a number of ticks. */
	static String time(int ticks) {
		int seconds = Math.round(ticks / 20.0F);
		if(seconds < 60) return StatCollector.translateToLocalFormatted("nei.thebetweenlands.seconds", seconds);
		if(seconds % 60 == 0) return StatCollector.translateToLocalFormatted("nei.thebetweenlands.minutes", seconds / 60);
		return StatCollector.translateToLocalFormatted("nei.thebetweenlands.minutesSeconds", seconds / 60, seconds % 60);
	}

	final class Page extends CachedRecipe {
		private final List<PositionedStack> in, other;
		private final PositionedStack out;
		final List<String> text;

		Page(Recipe r) {
			this.in = positioned(r.in);
			this.other = positioned(r.other);
			this.out = r.out == null ? null : positioned(Collections.singletonList(r.out)).get(0);
			this.text = r.text;
		}

		private List<PositionedStack> positioned(List<Slot> slots) {
			List<PositionedStack> list = new ArrayList<PositionedStack>();
			// one stack with a wildcard is spread out by NEI, a list of ours keeps its order
			for(Slot s : slots) list.add(new PositionedStack(s.stacks.length == 1 ? s.stacks[0] : Arrays.asList(s.stacks), s.x, s.y, s.stacks.length == 1));
			return list;
		}

		private void turn(PositionedStack s) {
			if(s.items != null && s.items.length > 1) s.setPermutationToRender(BLRecipePage.this.cycleticks / 25 % s.items.length);
		}

		@Override
		public PositionedStack getResult() {
			if(this.out != null) this.turn(this.out);
			return this.out;
		}

		@Override
		public List<PositionedStack> getIngredients() {
			for(PositionedStack s : this.in) this.turn(s);
			return this.in;
		}

		@Override
		public List<PositionedStack> getOtherStacks() {
			for(PositionedStack s : this.other) this.turn(s);
			return this.other;
		}
	}

	private void add(List<Recipe> recipes) {
		for(Recipe r : recipes) this.arecipes.add(new Page(r));
	}

	@Override
	public String getRecipeName() {
		return StatCollector.translateToLocal("nei.thebetweenlands." + this.key());
	}

	@Override
	public String getOverlayIdentifier() {
		return id(this.key());
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results) {
		if(id(this.key()).equals(outputId)) this.add(this.all());
		else super.loadCraftingRecipes(outputId, results);
	}

	@Override
	public void loadCraftingRecipes(ItemStack result) {
		if(result != null) this.add(this.making(result));
	}

	@Override
	public void loadUsageRecipes(ItemStack used) {
		if(used != null) this.add(this.using(used));
	}

	@Override
	public void loadTransferRects() {
		this.transferRects.add(new RecipeTransferRect(this.arrow(), id(this.key())));
	}

	/** Original NEI: the pages are taller than the half of its window. */
	@Override
	public int recipiesPerPage() {
		return 1;
	}

	/** GTNH NEI only (no Override: the original does not have it). */
	public int getRecipeHeight(int recipe) {
		return this.height();
	}

	@Override
	public void drawBackground(int recipe) {
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation(this.getGuiTexture()));
		this.drawMachine();
		GL11.glDisable(GL11.GL_BLEND);
	}

	@Override
	public void drawExtras(int recipe) {
		FontRenderer font = Minecraft.getMinecraft().fontRenderer;
		int y = this.textY();
		for(String line : ((Page) this.arecipes.get(recipe)).text) {
			for(Object part : font.listFormattedStringToWidth(line, 162)) {
				String s = (String) part;
				font.drawString(s, 83 - font.getStringWidth(EnumChatFormatting.getTextWithoutFormattingCodes(s)) / 2, y, TEXT_COLOR);
				y += LINE;
			}
		}
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	static void draw(int x, int y, int u, int v, int width, int height) {
		Gui.func_146110_a(x, y, u, v, width, height, 256.0F, 256.0F);
	}

	/** 0 to size and again, one round in the given number of ticks. */
	int progress(int size, int ticks) {
		return this.cycleticks % ticks * size / ticks;
	}
}
