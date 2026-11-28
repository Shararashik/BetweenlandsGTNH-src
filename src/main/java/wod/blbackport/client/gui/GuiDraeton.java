package wod.blbackport.client.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.draeton.DraetonContainers;
import wod.blbackport.entity.draeton.EntityDraeton;
import wod.blbackport.network.BLBNetwork;

/** 1.12 GuiDraetonUpgrades (puller slots; the background shows the leak damage) and GuiDraetonBurner. */
@SideOnly(Side.CLIENT)
public final class GuiDraeton {

    /** 0.147: GUI draws below rely on blending (see-through parts of the textures); vanilla leaves it to the caller. */
    static void blend() {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
    }


    private GuiDraeton() {}

    public static class Pullers extends GuiContainer {
        private static final ResourceLocation[] TEX = new ResourceLocation[4];
        static {
            for (int i = 0; i < 4; i++) TEX[i] = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/gui/draeton_upgrades_" + i + ".png");
        }
        private final EntityDraeton draeton;

        public Pullers(InventoryPlayer inv, EntityDraeton d) {
            super(new DraetonContainers.Pullers(inv, d));
            this.draeton = d;
            this.xSize = 182;
            this.ySize = 256;
        }

        @Override
        protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
            GL11.glColor4f(1, 1, 1, 1);
            blend();
            int stage = Math.min((this.draeton.leaks.size() + 1) / 2, 3);
            this.mc.getTextureManager().bindTexture(TEX[stage]);
            this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
        }

        @Override
        protected void drawGuiContainerForegroundLayer(int mx, int my) {
            this.fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), this.xSize - 170, this.ySize - 93, 4210752);
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            super.drawScreen(mx, my, pt);
            for (int i = 0; i < 11; i++) {
                Slot s = (Slot) this.inventorySlots.inventorySlots.get(i);
                if (!s.getHasStack() && this.func_146978_c(s.xDisplayPosition, s.yDisplayPosition, 16, 16, mx, my)) {
                    String key = i < 6 ? "gui.wodblbackport.draeton.puller" : i < 10 ? "gui.wodblbackport.draeton.upgradeUtility" : "gui.wodblbackport.draeton.upgradeAnchor";
                    List<String> lines = new ArrayList<String>(Arrays.asList(StatCollector.translateToLocal(key).split("\\\\n")));
                    this.func_146283_a(lines, mx, my);
                }
            }
        }
    }

    public static class Burner extends GuiContainer {
        private static final ResourceLocation TEX = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/gui/draeton_burner.png");
        private final EntityDraeton draeton;

        public Burner(InventoryPlayer inv, EntityDraeton d) {
            super(new DraetonContainers.Burner(inv, d));
            this.draeton = d;
            this.xSize = 182;
            this.ySize = 222;
        }

        @SuppressWarnings("unchecked")
        @Override
        public void initGui() { // initGui
            super.initGui();
            this.buttonList.add(new GuiButton(0, this.guiLeft + 71, this.guiTop + 110, 40, 20, StatCollector.translateToLocal("gui.wodblbackport.draeton.purge")));
        }

        @Override
        protected void actionPerformed(GuiButton b) { // actionPerformed
            if (b.id == 0) BLBNetwork.channel.sendToServer(new BLBNetwork.DraetonPurge(this.draeton));
        }

        @Override
        protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
            GL11.glColor4f(1, 1, 1, 1);
            blend(); // 0.147: the textures have see-through parts (the fuel gauge); without blending they were black in a pack without other mods
            this.mc.getTextureManager().bindTexture(TEX);
            this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
        }

        @Override
        protected void drawGuiContainerForegroundLayer(int mx, int my) {
            String title = StatCollector.translateToLocal("container.wodblbackport.draetonBurner");
            this.fontRendererObj.drawString(title, this.xSize / 2 - this.fontRendererObj.getStringWidth(title) / 2, 5, 4210752);
            this.fontRendererObj.drawString(StatCollector.translateToLocal("container.inventory"), this.xSize - 170, this.ySize - 93, 4210752);
            GL11.glColor4f(1, 1, 1, 1);
            blend(); // 0.147: the textures have see-through parts (the fuel gauge); without blending they were black in a pack without other mods
            this.mc.getTextureManager().bindTexture(TEX);
            if (this.draeton.isBurnerRunning()) this.drawTexturedModalRect(81, 18, 176, 0, 14, 14);
            GL11.glColor4f(0.0F, 0.9F, 0.63F, 1.0F);
            int h = (int) Math.ceil(this.draeton.getBurnerFuel() / (float) EntityDraeton.MAX_FUEL * 57);
            if (h > 0) this.drawTexturedModalRect(82, 14 + 57 - h, 191, 57 + 24 - h, 24, h);
            GL11.glColor4f(1, 1, 1, 1);
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            super.drawScreen(mx, my, pt);
            if (mx >= this.guiLeft + 79 && my >= this.guiTop + 13 && mx < this.guiLeft + 103 && my < this.guiTop + 105) {
                List<String> tip = new ArrayList<String>();
                int fuel = this.draeton.getBurnerFuel();
                if (fuel > 0) {
                    tip.add((int) Math.ceil(fuel / (float) EntityDraeton.MAX_FUEL * 100) + "%");
                    tip.add("§7" + StatCollector.translateToLocalFormatted("gui.wodblbackport.draeton.burnerTime", fuel / 20 / 60, String.format("%02d", fuel / 20 % 60)));
                } else {
                    tip.add(StatCollector.translateToLocal("gui.wodblbackport.draeton.fuel"));
                }
                this.func_146283_a(tip, mx, my);
            }
        }
    }
}
