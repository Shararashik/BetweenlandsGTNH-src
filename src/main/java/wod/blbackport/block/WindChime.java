package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Field;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.events.EnvironmentEvent;
import thebetweenlands.world.events.TimedEnvironmentEvent;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.block.ModelWindChime;

/**
 * 3.9.6 Wind Chime (BlockWindChime + TileEntityWindChime), hung under a block (solid bottom). It foresees the Betweenlands
 * environment events: here the timed events of BL 1.7.10 (Blood Sky, Heavy Rain, Dense Fog, Auroras: TimedEnvironmentEvent
 * counts down "time" to the next switch, so an inactive one starts in "time" ticks). The soonest one that starts within
 * the 1.12 window (6000 ticks, attuned 12000) is foreseen: the chime swings and rings with that event's 1.12 chime sound,
 * more often the nearer it is, with coloured spell particles (1.12 draws event "vision" orbs, not ported). Right click
 * attunes it to the next event (or back to any), chat as 1.12. Only in the Betweenlands. Idle it sways and now and then
 * rings in the wind (chimes_wind). Recipe 1.12: reed rope / octine ingot, reed rope, octine ingot / octine ingot,
 * orange dentrothyst, octine ingot (author: octine ingots in place of the ancient remnants).
 */
public final class WindChime {

    public static Block windChime;
    public static final String[] EVENTS = {"bloodSky", "heavyRain", "denseFog", "auroras", "thunderstorm"}; // 0.143: + the 1.12 Thunderstorm
    private static final int[] COLORS = {0xC81818, 0x4060A0, 0xA0A8A0, 0x40E0A0, 0x8066FF};

    private WindChime() {}

    public static void register() {
        windChime = GameRegistry.registerBlock(new ChimeBlock(), "windChime");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":windChime");
        ItemStack rope = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1);
        ItemStack octine = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.OCTINE_INGOT, 1);
        GameRegistry.addRecipe(new ItemStack(windChime), " R ", "ARA", "ADA", 'R', rope, 'A', octine, 'D', new ItemStack(BLBlockRegistry.dentrothyst, 1, 1));
    }

    public static class ChimeBlock extends BlockContainer {
        public ChimeBlock() {
            super(Material.iron);
            this.setHardness(0.5F);
            this.setStepSound(Block.soundTypeMetal);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".windChime");
            this.setCreativeTab(BLCreativeTabs.blocks);
            this.setBlockBounds(0.25F, 0.1F, 0.25F, 0.75F, 1.0F, 0.75F);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

        @Override
        public int getRenderType() { return -1; }

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; } // no collision

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) { this.blockIcon = reg.registerIcon("thebetweenlands:octineBlock"); }

        private static boolean canHang(World w, int x, int y, int z) { return w.isSideSolid(x, y + 1, z, ForgeDirection.DOWN); }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) { return super.canPlaceBlockAt(w, x, y, z) && canHang(w, x, y, z); }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block n) {
            if (!w.isRemote && !canHang(w, x, y, z)) {
                this.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
                w.setBlockToAir(x, y, z);
            }
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
            if (w.isRemote) return true;
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof Tile) {
                Tile t = (Tile) te;
                t.attuned = t.attuned + 1 >= EVENTS.length ? -1 : t.attuned + 1;
                t.predicted = -1;
                t.markForUpdate();
                p.addChatMessage(t.attuned < 0 ? new ChatComponentTranslation("chat.wodblbackport.windChime.any")
                        : new ChatComponentTranslation("chat.wodblbackport.windChime.attuned", new ChatComponentTranslation("event." + EVENTS[t.attuned] + ".name")));
            }
            return true;
        }
    }

    public static class Tile extends TileEntity {
        public int attuned = -1, predicted = -1, ticksUntilEvent = -1;
        public int renderTicks, ticksUntilChimes, chimeTicks, prevChimeTicks;
        private int nextChime = 100;

        public int maxPredictionTime() { return this.attuned >= 0 ? 12000 : 6000; }

        public void markForUpdate() {
            this.markDirty();
            if (this.worldObj != null) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        private static int timeUntil(TimedEnvironmentEvent e) {
            return e.time;
        }

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            if (w.isRemote) {
                this.renderTicks++;
                if (this.ticksUntilChimes > 0) {
                    this.ticksUntilChimes--;
                    if (this.ticksUntilChimes <= 4) this.chimeTicks += 25;
                }
                this.prevChimeTicks = this.chimeTicks;
                this.chimeTicks = Math.max(this.chimeTicks - 1, 0);
                this.clientChimes();
                return;
            }
            if (w.getTotalWorldTime() % 20 != 0) return;
            int best = -1, bestTime = Integer.MAX_VALUE;
            if (w.provider instanceof WorldProviderBetweenlands) {
                for (int i = 0; i < EVENTS.length; i++) {
                    if (this.attuned >= 0 && this.attuned != i) continue;
                    EnvironmentEvent e = ((WorldProviderBetweenlands) w.provider).getWorldData().getEnvironmentEventRegistry().forName(EVENTS[i]);
                    if (!(e instanceof TimedEnvironmentEvent) || e.isActive()) continue;
                    int t = timeUntil((TimedEnvironmentEvent) e);
                    if (t > 0 && t < this.maxPredictionTime() && t < bestTime) {
                        best = i;
                        bestTime = t;
                    }
                }
            }
            boolean changed = best != this.predicted || (best >= 0 && Math.abs(bestTime - this.ticksUntilEvent) > 200);
            this.predicted = best;
            this.ticksUntilEvent = best >= 0 ? bestTime : -1;
            if (changed) this.markForUpdate();
        }

        /** Client: ring for the foreseen event (more often the nearer it is) or now and then in the wind. */
        private void clientChimes() {
            World w = this.worldObj;
            Random r = w.rand;
            if (this.ticksUntilEvent > 0) this.ticksUntilEvent--;
            if (--this.nextChime > 0) return;
            double x = this.xCoord + 0.5D, y = this.yCoord + 0.5D, z = this.zCoord + 0.5D;
            if (this.predicted >= 0) {
                float near = 1.0F - Math.min(1.0F, Math.max(0, this.ticksUntilEvent) / (float) this.maxPredictionTime());
                this.nextChime = (int) (300 - 240 * near) + r.nextInt(40);
                this.ticksUntilChimes = 10;
                w.playSound(x, y, z, WoDBetweenlandsBackport.MODID + ":windChime." + EVENTS[this.predicted], 1.0F, 1.0F, false); // playSound
                int c = COLORS[this.predicted];
                for (int i = 0; i < 12; i++) {
                    w.spawnParticle("mobSpell", x + (r.nextDouble() - 0.5D), y - 0.3D + r.nextDouble() * 0.6D, z + (r.nextDouble() - 0.5D),
                            (c >> 16 & 255) / 255.0D, (c >> 8 & 255) / 255.0D, (c & 255) / 255.0D);
                }
            } else {
                this.nextChime = 400 + r.nextInt(800);
                if (w.canBlockSeeTheSky(this.xCoord, this.yCoord, this.zCoord) || r.nextInt(3) == 0) { // canBlockSeeTheSky: more wind outside
                    this.ticksUntilChimes = 6;
                    w.playSound(x, y, z, WoDBetweenlandsBackport.MODID + ":windChime.wind", 0.5F, 0.9F + r.nextFloat() * 0.2F, false);
                }
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.attuned = n.hasKey("Attuned") ? n.getInteger("Attuned") : -1;
            this.predicted = n.hasKey("Predicted") ? n.getInteger("Predicted") : -1;
            this.ticksUntilEvent = n.getInteger("TicksUntil");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("Attuned", this.attuned);
            n.setInteger("Predicted", this.predicted);
            n.setInteger("TicksUntil", this.ticksUntilEvent);
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
        }
    }

    /** 1.12 RenderWindChime: the model under the block, swinging by the chime strength. */
    @SideOnly(Side.CLIENT)
    public static class Renderer extends TileEntitySpecialRenderer implements net.minecraftforge.client.IItemRenderer {
        private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/wind_chime.png");
        private final ModelWindChime model = new ModelWindChime();

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            Tile t = te instanceof Tile ? (Tile) te : null;
            this.bindTexture(TEXTURE);
            GL11.glPushMatrix();
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glTranslated(x + 0.5D, y + 1.5D, z + 0.5D);
            GL11.glScalef(1, -1, -1);
            if (t != null) {
                this.model.render(t.renderTicks + pt, Math.min((t.prevChimeTicks + (t.chimeTicks - t.prevChimeTicks) * pt) / 100.0F, 1.25F));
            } else {
                this.model.render(0, 0);
            }
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }

        @Override
        public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

        @Override
        public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) { return true; }

        @Override
        public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
            net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
            GL11.glPushMatrix();
            if (type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY) GL11.glTranslatef(0, -0.5F, 0);
            else GL11.glTranslatef(0.5F, 0, 0.5F);
            GL11.glTranslatef(0, 1.5F, 0);
            GL11.glScalef(1, -1, -1);
            this.model.render(0, 0);
            GL11.glPopMatrix();
        }
    }
}
