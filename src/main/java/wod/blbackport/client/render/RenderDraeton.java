package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.draeton.ModelDraetonBalloon;
import wod.blbackport.client.model.draeton.ModelDraetonCarriage;
import wod.blbackport.entity.draeton.EntityDraeton;

/**
 * 1.12 RenderDraeton: the ropes carriage - balloon and carriage - pullers (green triangle strips), the balloon at the
 * client-simulated position, its leak holes, the carriage with the hit wobble. Drawn without blending (shaderpack: no
 * see-through); the leak holes with alpha test and polygon offset instead of a depth mask.
 */
@SideOnly(Side.CLIENT)
public class RenderDraeton extends Render {

    private static final ResourceLocation TEX = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_carriage.png");
    private static final ResourceLocation TEX_BALLOON = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_balloon.png");
    private static final ResourceLocation TEX_HOLE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/leakage_hole.png");

    private static final ResourceLocation TEX_ANCHOR = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_upgrade_anchor.png");
    private static final ResourceLocation TEX_PULLEY = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_upgrade_pulley.png");
    private static final ResourceLocation TEX_CRAFTING = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_upgrade_crafting.png");
    private static final ResourceLocation TEX_STORAGE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_upgrade_storage.png");
    private static final ResourceLocation TEX_FURNACE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/draeton/draeton_upgrade_furnace.png");
    static final wod.blbackport.client.model.draeton.ModelDraetonUpgradeAnchor ANCHOR = new wod.blbackport.client.model.draeton.ModelDraetonUpgradeAnchor();
    static final wod.blbackport.client.model.draeton.ModelDraetonUpgradePulley PULLEY = new wod.blbackport.client.model.draeton.ModelDraetonUpgradePulley();
    static final wod.blbackport.client.model.draeton.ModelDraetonUpgradeCrafting CRAFTING = new wod.blbackport.client.model.draeton.ModelDraetonUpgradeCrafting();
    static final wod.blbackport.client.model.draeton.ModelDraetonUpgradeStorage STORAGE = new wod.blbackport.client.model.draeton.ModelDraetonUpgradeStorage();
    static final wod.blbackport.client.model.draeton.ModelDraetonUpgradeFurnace FURNACE = new wod.blbackport.client.model.draeton.ModelDraetonUpgradeFurnace();
    static final ModelDraetonCarriage CARRIAGE = new ModelDraetonCarriage();
    static final ModelDraetonBalloon BALLOON = new ModelDraetonBalloon();

    public RenderDraeton() {
        this.shadowSize = 1.0F; // shadowSize
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEX; }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityDraeton e = (EntityDraeton) entity;
        double rx = RenderManager.renderPosX, ry = RenderManager.renderPosY, rz = RenderManager.renderPosZ;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);

        for (int i = 0; i < 8; i++) { // carriage - balloon
            double[] b = e.balloonRope(i, pt);
            double[] c = e.carriageRope(i, pt);
            GL11.glPushMatrix();
            GL11.glTranslated(c[0], c[1], c[2]);
            rope(b[0] - rx - x - c[0], b[1] - ry - y - c[1] + 0.05D, b[2] - rz - z - c[2]);
            GL11.glPopMatrix();
        }
        for (int slot = 0; slot < 6; slot++) { // carriage - pullers
            Entity p = e.getClientPuller(slot);
            if (p == null) continue;
            double[] pp = e.pullPoint(slot, pt);
            double px = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - rx;
            double py = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - ry;
            double pz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - rz;
            GL11.glPushMatrix();
            GL11.glTranslated(pp[0], pp[1], pp[2]);
            rope(px - x - pp[0], py - y - pp[1] + 0.25D, pz - z - pp[2]);
            GL11.glPopMatrix();
        }

        if (e.up.hasAnchor() && e.up.anchorKnown) { // 0.124: anchor on its rope (1.12)
            double[] pp = e.carriagePoint(0.0D, 0.025D, 1.25D, pt);
            double ax = e.up.prevAnchorX + (e.up.anchorX - e.up.prevAnchorX) * pt - rx;
            double ay = e.up.prevAnchorY + (e.up.anchorY - e.up.prevAnchorY) * pt - ry;
            double az = e.up.prevAnchorZ + (e.up.anchorZ - e.up.prevAnchorZ) * pt - rz;
            GL11.glPushMatrix();
            GL11.glTranslated(pp[0], pp[1], pp[2]);
            rope(ax - x - pp[0], ay - y - pp[1] + 0.25D, az - z - pp[2]);
            GL11.glTranslated(ax - x - pp[0], ay - y - pp[1] + 0.3D, az - z - pp[2]);
            GL11.glScalef(-1, -1, 1);
            this.bindTexture(TEX_ANCHOR);
            ANCHOR.render(e, 0, 0, 0, 0, 0, 0.0625F);
            GL11.glPopMatrix();
        }

        float pitch = e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * pt;
        float roll = e.prevRotationRoll + (e.rotationRoll - e.prevRotationRoll) * pt;
        double[] b = e.getBalloonPos(pt);
        GL11.glPushMatrix();
        GL11.glTranslated(b[0] - rx - x, b[1] - ry - y, b[2] - rz - z);
        GL11.glScalef(-1, -1, 1);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glRotatef(roll, 0, 0, 1);
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 22.0F / 16.0F, 0);
        this.bindTexture(TEX_BALLOON);
        BALLOON.renderBalloon(0.0625F);
        GL11.glPopMatrix();

        if (!e.leaks.isEmpty()) {
            this.bindTexture(TEX_HOLE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1.0F, -10.0F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            Tessellator t = Tessellator.instance;
            for (EntityDraeton.Leak l : e.leaks) {
                double nx = -l.dx, ny = -l.dy, nz = l.dz;
                double ux = 0, uy = 0.7071D, uz = 0.7071D;
                double sx = ny * uz - nz * uy, sy = nz * ux - nx * uz, sz = nx * uy - ny * ux; // normal x up
                double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
                if (sl < 1.0E-4D) { sx = 1; sy = 0; sz = 0; sl = 1; }
                sx /= sl; sy /= sl; sz /= sl;
                double tx = sy * nz - sz * ny, ty = sz * nx - sx * nz, tz = sx * ny - sy * nx; // side x normal
                double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
                tx /= tl; ty /= tl; tz /= tl;
                sx *= 0.5D; sy *= 0.5D; sz *= 0.5D; tx *= 0.5D; ty *= 0.5D; tz *= 0.5D;
                double ox = -l.px, oy = -l.py, oz = l.pz;
                t.startDrawingQuads();
                t.setNormal((float) -nx, (float) -ny, (float) -nz);
                t.addVertexWithUV(ox - sx - tx, oy - sy - ty, oz - sz - tz, 0, 0);
                t.addVertexWithUV(ox - sx + tx, oy - sy + ty, oz - sz + tz, 0, 1);
                t.addVertexWithUV(ox + sx + tx, oy + sy + ty, oz + sz + tz, 1, 1);
                t.addVertexWithUV(ox + sx - tx, oy + sy - ty, oz + sz - tz, 1, 0);
                t.draw();
            }
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPolygonOffset(0.0F, 0.0F);
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        }
        GL11.glPopMatrix();

        GL11.glTranslatef(0, 1.5F, 0);
        GL11.glScalef(-1, -1, 1);
        GL11.glRotatef(yaw, 0, 1, 0);
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glRotatef(roll, 0, 0, 1);
        float hit = e.getTimeSinceHit() - pt;
        float dmg = Math.max(0.0F, e.getDamageTaken() - pt);
        if (hit > 0.0F) GL11.glRotatef(MathHelper.sin(hit) * hit * dmg / 10.0F, 0, 0, 1);
        GL11.glRotatef(180, 0, 1, 0);
        this.bindTexture(TEX);
        CARRIAGE.renderCarriage(0.0625F);

        // 0.124: upgrades on the carriage (1.12: pulley for the anchor, furnace, pouch, crafting)
        for (int i = 0; i < 5; i++) {
            net.minecraft.item.ItemStack s = e.up.get(i);
            if (s == null) continue;
            net.minecraft.client.model.ModelBase model;
            if (i == 4) { model = PULLEY; this.bindTexture(TEX_PULLEY); }
            else if (wod.blbackport.content.DraetonItems.isFurnaceUpgrade(s)) { model = FURNACE; this.bindTexture(TEX_FURNACE); }
            else if (wod.blbackport.content.DraetonItems.isStorageUpgrade(s)) { model = STORAGE; this.bindTexture(TEX_STORAGE); }
            else if (wod.blbackport.content.DraetonItems.isCraftingUpgrade(s)) { model = CRAFTING; this.bindTexture(TEX_CRAFTING); }
            else continue;
            e.upgradeCounterRoll = i == 4 ? 0 : (i == 0 || i == 2 ? -roll : roll);
            e.upgradeOpenTicks = i < 4 ? e.up.openTicks(i, pt) : 0;
            double[] p = wod.blbackport.entity.draeton.DraetonUpgrades.upgradePointRaw(i, 0);
            GL11.glPushMatrix();
            GL11.glTranslated(p[0], p[1], -p[2]);
            GL11.glRotatef(wod.blbackport.entity.draeton.DraetonUpgrades.upgradeRotY(i), 0, 1, 0);
            model.render(e, 0, 0, e.ticksExisted + pt, 0, 0, 0.0625F);
            GL11.glPopMatrix();
        }

        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    /** 1.12 renderConnection: two crossed green strips, sagging. */
    static void rope(double dx, double dy, double dz) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        Tessellator t = Tessellator.instance;
        for (int pass = 0; pass < 2; pass++) {
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= 24; i++) {
                if (i % 2 == 0) t.setColorRGBA_F(29 / 255.0F, 72 / 255.0F, 29 / 255.0F, 1.0F);
                else t.setColorRGBA_F(21 / 255.0F, 52 / 255.0F, 21 / 255.0F, 1.0F);
                float p = i / 24.0F;
                double ym = dy < 0 ? p * Math.sqrt(p) : p * p;
                double yy = dy * (ym + p) * 0.5D;
                if (pass == 0) {
                    t.addVertex(dx * p, yy, dz * p);
                    t.addVertex(dx * p + 0.025D, yy + 0.025D, dz * p);
                } else {
                    t.addVertex(dx * p, yy + 0.025D, dz * p);
                    t.addVertex(dx * p + 0.025D, yy, dz * p + 0.025D);
                }
            }
            t.draw();
        }
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    /** 0.124: the upgrade items, drawn as their models (1.12 item models). */
    public static class UpgradeItemRenderer implements IItemRenderer {
        @Override
        public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

        @Override
        public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
            return type == ItemRenderType.ENTITY || type == ItemRenderType.INVENTORY;
        }

        @Override
        public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
            GL11.glPushMatrix();
            // 0.125: each model centred on its own bounds (in model pixels) and fitted into the item cube
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            net.minecraft.client.model.ModelBase model;
            float cx, cy, cz, size;
            if (wod.blbackport.content.DraetonItems.isAnchorUpgrade(item)) {
                mc.getTextureManager().bindTexture(TEX_ANCHOR);
                model = ANCHOR; cx = 0; cy = 7; cz = 0; size = 14;
            } else if (wod.blbackport.content.DraetonItems.isFurnaceUpgrade(item)) {
                mc.getTextureManager().bindTexture(TEX_FURNACE);
                model = FURNACE; cx = 0; cy = 0; cz = 0; size = 13;
            } else {
                mc.getTextureManager().bindTexture(TEX_CRAFTING);
                model = CRAFTING; cx = 5; cy = 3; cz = 0; size = 14;
            }
            float k = 0.95F * 16.0F / size;
            if (type == ItemRenderType.ENTITY) k *= 0.6F;
            else if (type == ItemRenderType.EQUIPPED || type == ItemRenderType.EQUIPPED_FIRST_PERSON) {
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                k *= 0.6F;
            }
            GL11.glScalef(-k, -k, k);
            GL11.glTranslatef(-cx / 16.0F, -cy / 16.0F, -cz / 16.0F);
            model.render(null, 0, 0, 0, 0, 0, 0.0625F);
            GL11.glPopMatrix();
        }
    }

    /** The Draeton item: the carriage model (1.12 item model draeton_carriage$from_item). */
    public static class ItemRenderer implements IItemRenderer {
        @Override
        public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

        @Override
        public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
            return type == ItemRenderType.ENTITY || type == ItemRenderType.INVENTORY;
        }

        @Override
        public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
            GL11.glPushMatrix();
            switch (type) {
                case INVENTORY:
                    GL11.glScalef(0.5F, 0.5F, 0.5F);
                    GL11.glTranslatef(0, 0.2F, 0);
                    break;
                case ENTITY:
                    GL11.glScalef(0.4F, 0.4F, 0.4F);
                    GL11.glTranslatef(0, 0.5F, 0);
                    break;
                default:
                    GL11.glTranslatef(0.5F, 0.5F, 0.5F);
                    GL11.glScalef(0.4F, 0.4F, 0.4F);
                    break;
            }
            GL11.glTranslatef(0, 1.5F, 0);
            GL11.glScalef(-1, -1, 1);
            net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(TEX);
            CARRIAGE.renderCarriage(0.0625F);
            GL11.glPopMatrix();
        }
    }
}
