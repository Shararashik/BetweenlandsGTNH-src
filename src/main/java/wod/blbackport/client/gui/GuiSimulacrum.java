package wod.blbackport.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.Simulacrum;

/** 0.131: the window of the offering table in front of a simulacrum (0.127: of the statue itself): effect, fuel (Sap Spit, one Minecraft day each) and the offering for Blessing. */
@SideOnly(Side.CLIENT)
public class GuiSimulacrum extends GuiContainer {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/gui/simulacrum.png");
    private final Simulacrum.Container c;

    public GuiSimulacrum(InventoryPlayer inv, wod.blbackport.block.OfferingTable.Tile table) {
        super(new Simulacrum.Container(inv, table));
        this.c = (Simulacrum.Container) this.inventorySlots;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraeton.blend(); // 0.147
        this.mc.getTextureManager().bindTexture(TEXTURE);
        int x = this.guiLeft, y = this.guiTop;
        this.drawTexturedModalRect(x, y, 0, 0, this.xSize, this.ySize);
        // 0.133: the offering slot (Spirit Fruit) only next to a statue with Blessing: drawn and placed only then
        net.minecraft.inventory.Slot offering = (net.minecraft.inventory.Slot) this.c.inventorySlots.get(1);
        boolean show = this.c.blessing();
        offering.xDisplayPosition = show ? 134 : -2000; // xDisplayPosition
        offering.yDisplayPosition = show ? 53 : -2000;
        if (show) this.drawTexturedModalRect(x + 133, y + 52, 43, 52, 18, 18); // the fuel slot frame, copied
        int w = (int) Math.ceil(this.c.fuel / (float) Simulacrum.FUEL_TICKS * 60);
        if (w > 0) this.drawTexturedModalRect(x + 65, y + 57, 0, 170, Math.min(60, w), 8);
    }

    private static String effectName(int e) {
        if (e < 0 || e >= Simulacrum.EFFECTS.length) e = 0;
        return StatCollector.translateToLocal("tooltip.wodblbackport.simulacrum.effect." + Simulacrum.EFFECTS[e]);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        String title = StatCollector.translateToLocal("tile.wodblbackport.offeringTable.name");
        this.fontRendererObj.drawString(title, this.xSize / 2 - this.fontRendererObj.getStringWidth(title) / 2, 6, 4210752);
        if (this.c.state == 0) {
            this.centre(StatCollector.translateToLocal("gui.wodblbackport.simulacrum.noStatue"), 26, 0x7F2F2F);
        } else {
            this.centre(StatCollector.translateToLocalFormatted("tooltip.wodblbackport.simulacrum.effect", effectName(this.c.effect)), 20, 0x404040);
            if (this.c.secondary != Simulacrum.NONE && this.c.secondary != this.c.effect) this.centre("§8+ " + effectName(this.c.secondary), 31, 0x404040);
            String state = this.c.state == 3 ? "gui.wodblbackport.simulacrum.wrongDimension" : this.c.state == 1 ? "gui.wodblbackport.simulacrum.dormant" : this.c.fuel > 0 ? "gui.wodblbackport.simulacrum.working" : "gui.wodblbackport.simulacrum.noFuel";
            this.centre(StatCollector.translateToLocal(state), 43, this.c.state == 2 && this.c.fuel > 0 ? 0x3F6F2F : 0x7F2F2F);
        }
        this.fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), 8, this.ySize - 94, 4210752);
    }

    private void centre(String s, int y, int color) {
        this.fontRendererObj.drawString(s, this.xSize / 2 - this.fontRendererObj.getStringWidth(s) / 2, y, color);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        super.drawScreen(mx, my, pt);
        List<String> tip = new ArrayList<String>();
        if (this.func_146978_c(65, 57, 60, 8, mx, my)) {
            int s = this.c.fuel / 20;
            tip.add(StatCollector.translateToLocalFormatted("gui.wodblbackport.simulacrum.fuelLeft", s / 60, String.format("%02d", s % 60)));
        } else if (this.func_146978_c(44, 53, 16, 16, mx, my) && this.c.table().getStackInSlot(0) == null) {
            tip.add(StatCollector.translateToLocal("gui.wodblbackport.simulacrum.fuelSlot"));
        } else if (this.c.blessing() && this.func_146978_c(134, 53, 16, 16, mx, my) && this.c.table().getStackInSlot(1) == null) {
            tip.add(StatCollector.translateToLocal("gui.wodblbackport.simulacrum.offeringSlot"));
        }
        if (!tip.isEmpty()) this.func_146283_a(tip, mx, my);
    }
}
