package wod.blbackport.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.Censer;

/**
 * 1.12 GuiCenser on its texture (176 x 256): input slot left (44, 103), fuel slot below (80, 139), the burning input in
 * the middle (80, 103; the stagnant water of the tank is drawn there as its fluid), the flame (177, 20, 14 x 14) shows
 * the fuel left, the smoke above (195, 1, 47 x 84, drawn at 67, 18) in the effect colour shows what is left of the
 * burning input. Tooltips on the middle slot (effect, amount left) and the flame (fuel seconds).
 */
@SideOnly(Side.CLIENT)
public class GuiCenser extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/gui/censer.png");
    private static final int[] COLORS = {0x808080, 0xC97C00, 0x6080FF, 0xB070FF, 0xFF6020, 0x60A060};
    private final Censer.Tile tile;

    public GuiCenser(InventoryPlayer inv, Censer.Tile tile) {
        super(new Censer.Container(inv, tile));
        this.tile = tile;
        this.xSize = 176; // xSize
        this.ySize = 256; // ySize
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) { // drawGuiContainerBackgroundLayer
        int x = this.guiLeft, y = this.guiTop;
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraeton.blend(); // 0.147
        this.mc.getTextureManager().bindTexture(TEXTURE);
        this.drawTexturedModalRect(x, y, 0, 0, 176, 256);

        int effect = this.tile.currentEffect();
        if (effect != 0 && this.tile.remaining() > 0) { // smoke: what is left of the burning input
            int h = (int) Math.ceil(84.0D * Math.min(1.0D, this.tile.remaining() / (double) this.tile.maxRemaining()));
            int c = COLORS[effect % COLORS.length];
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, this.tile.running() ? 1.0F : 0.5F);
            this.drawTexturedModalRect(x + 67, y + 18 + 84 - h, 195, 1 + 84 - h, 47, h);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDisable(GL11.GL_BLEND);
        }
        if (this.tile.fuelTicks() > 0 && this.tile.maxFuelTicks() > 0) { // flame: fuel left
            int h = (int) Math.ceil(14.0D * Math.min(1.0D, this.tile.fuelTicks() / (double) this.tile.maxFuelTicks()));
            this.drawTexturedModalRect(x + 81, y + 122 + 14 - h, 177, 20 + 14 - h, 14, h);
        }
        FluidStack f = this.tile.fluid();
        if (f != null && f.amount > 0 && f.getFluid() != null && f.getFluid().getStillIcon() != null) { // tank in the middle slot
            IIcon icon = f.getFluid().getStillIcon();
            this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            int h = Math.max(1, (int) Math.ceil(16.0D * f.amount / (double) this.tile.tankCapacity()));
            int c = f.getFluid().getColor(f);
            GL11.glColor4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1.0F);
            double x0 = x + 80, y0 = y + 103 + 16 - h, x1 = x + 96, y1 = y + 119;
            double u0 = icon.getMinU(), u1 = icon.getMaxU(), v0 = icon.getInterpolatedV(16 - h), v1 = icon.getMaxV();
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.addVertexWithUV(x0, y1, this.zLevel, u0, v1);
            t.addVertexWithUV(x1, y1, this.zLevel, u1, v1);
            t.addVertexWithUV(x1, y0, this.zLevel, u1, v0);
            t.addVertexWithUV(x0, y0, this.zLevel, u0, v0);
            t.draw();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) { // drawGuiContainerForegroundLayer
        ItemStack burning = this.tile.burning();
        if (burning != null && (this.tile.fluid() == null || this.tile.currentEffect() != 5)) {
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            RenderHelper.enableGUIStandardItemLighting(); // enableGUIStandardItemLighting
            itemRender.renderItemAndEffectIntoGUI(this.fontRendererObj, this.mc.getTextureManager(), burning, 80, 103); // renderItemAndEffectIntoGUI
            RenderHelper.disableStandardItemLighting(); // disableStandardItemLighting
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_LIGHTING);
        }
    }

    @Override
    public void drawScreen(int mx, int my, float pt) { // drawScreen
        super.drawScreen(mx, my, pt);
        List<String> tip = new ArrayList<String>();
        if (this.func_146978_c(80, 103, 16, 16, mx, my)) { // isPointInRegion: the middle slot
            int effect = this.tile.currentEffect();
            FluidStack f = this.tile.fluid();
            if (effect == 0 && (f == null || f.amount <= 0)) {
                tip.add(StatCollector.translateToLocal("gui.wodblbackport.censer.empty"));
            } else {
                if (f != null && f.amount > 0) tip.add(f.getLocalizedName() + ": " + f.amount + " / " + this.tile.tankCapacity() + " mB");
                if (effect != 0) {
                    tip.add(StatCollector.translateToLocalFormatted("gui.wodblbackport.censer.effect", StatCollector.translateToLocal("chat.wodblbackport.censer.effect." + effect)));
                    if (effect != 5) tip.add(StatCollector.translateToLocalFormatted("gui.wodblbackport.censer.left", this.tile.remaining(), this.tile.maxRemaining()));
                    if (!this.tile.running()) tip.add("§7" + StatCollector.translateToLocal("gui.wodblbackport.censer.idle"));
                }
            }
        } else if (this.func_146978_c(81, 122, 14, 14, mx, my)) { // the flame
            tip.add(StatCollector.translateToLocalFormatted("gui.wodblbackport.censer.fuel", this.tile.fuelTicks() / 20));
        }
        if (!tip.isEmpty()) this.func_146283_a(tip, mx, my); // drawHoveringText
    }
}
