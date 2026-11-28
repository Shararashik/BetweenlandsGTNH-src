package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.block.ModelPuffshroom;
import wod.blbackport.content.MudDungeonBlocks;

/**
 * 3.9.6 Puffshroom (BlockPuffshroom + TileEntityPuffshroom + EntitySporeJet): a floor block of the Sludge Worm Dungeon
 * that looks like cracked mud tiles. A player (not creative) within 2 blocks makes the mushroom rise out of it (1.12
 * animation stages 1..4 of 8, 8, 8 and 12 ticks), it puffs (sound, spore jet 1.6 x 3 for 15 ticks) and goes back down;
 * 120 ticks cooldown. A player touched by the spore jet drops the stack in his hand, unless he wears the silk mask (1.12).
 * Right click or breaking with shears (vanilla or syrmorite): 1..2 Puffshroom Tendrils (1.12 loot), the block becomes
 * cracked mud tiles. Hardness 8. Tendril 6 / 0.6, smoked tendril 8 / 0.8 (1.12 smoking rack not ported: furnace).
 * The generator puts it back where 1.12 has it (new dungeons; 0.69..0.105 had a decayed tile there).
 */
public final class Puffshroom {

    public static Block puffshroom;
    public static Item tendril, tendrilSmoked;
    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/puffshroom.png");

    private Puffshroom() {}

    public static void register() {
        puffshroom = GameRegistry.registerBlock(new PuffBlock(), "puffshroom");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":puffshroom");
        tendril = new ItemFood(6, 0.6F, false).setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".puffshroomTendril")
                .setTextureName(WoDBetweenlandsBackport.MODID + ":food/puffshroom_tendril").setCreativeTab(BLCreativeTabs.items);
        tendrilSmoked = new ItemFood(8, 0.8F, false).setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".puffshroomTendrilSmoked")
                .setTextureName(WoDBetweenlandsBackport.MODID + ":food/puffshroom_tendril_smoked").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(tendril, "puffshroomTendril");
        GameRegistry.registerItem(tendrilSmoked, "puffshroomTendrilSmoked");
        GameRegistry.addSmelting(tendril, new ItemStack(tendrilSmoked), 0.35F);
    }

    static boolean isShears(ItemStack s) {
        return s != null && (s.getItem() instanceof ItemShears || s.getItem() == BLItemRegistry.syrmoriteShears);
    }

    public static class PuffBlock extends BlockContainer {
        public PuffBlock() {
            super(Material.rock);
            this.setHardness(8.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".puffshroom");
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

        @Override
        public int getRenderType() { return 0; } // a plain cube; the mushroom is the TESR

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {}

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return MudDungeonBlocks.mudTiles.getIcon(side, side == 1 ? 2 : 0); }

        /** 1.12 tryHarvestWithShears: tendrils, the block turns into cracked mud tiles, the shears take 1 damage. */
        private static boolean harvest(World w, int x, int y, int z, EntityPlayer p, ItemStack held) {
            if (!isShears(held)) return false;
            if (!w.isRemote) {
                int n = 1 + w.rand.nextInt(2);
                EntityItem e = new EntityItem(w, x + 0.5D, y + 1.0D, z + 0.5D, new ItemStack(tendril, n));
                w.spawnEntityInWorld(e);
                w.setBlock(x, y, z, MudDungeonBlocks.mudTiles, 2, 3);
                held.damageItem(1, p);
            }
            return true;
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
            return harvest(w, x, y, z, p, p.getCurrentEquippedItem());
        }

        @Override
        public void onBlockClicked(World w, int x, int y, int z, EntityPlayer p) { // onBlockClicked: shears harvest too
            harvest(w, x, y, z, p, p.getCurrentEquippedItem());
        }
    }

    // ------------------------------------------------------------------------------------------------ tile

    public static class Tile extends TileEntity {
        public int animation1, prevAnimation1, animation2, prevAnimation2, animation3, prevAnimation3, animation4, prevAnimation4;
        public int cooldown, renderTicks, prevRenderTicks, pauseCount = 30;
        public boolean active1, active2, active3, active4, active5, pause;

        @Override
        public void updateEntity() { // 1.12 update, line by line
            World w = this.worldObj;
            this.prevAnimation1 = this.animation1;
            this.prevAnimation2 = this.animation2;
            this.prevAnimation3 = this.animation3;
            this.prevAnimation4 = this.animation4;
            this.prevRenderTicks = this.renderTicks;
            if (!w.isRemote && this.cooldown <= 0 && w.getTotalWorldTime() % 5 == 0) this.findEnemy();
            if ((this.active1 || this.active5) && w.isRemote && this.animation1 < 3) {
                Random r = w.rand;
                int n = 5 + r.nextInt(2);
                for (int i = 0; i < n; i++) {
                    w.spawnParticle("blockcrack_" + Block.getIdFromBlock(MudDungeonBlocks.mudTiles) + "_2",
                            this.xCoord + 0.5D + r.nextDouble() * 0.1D - 0.05D, this.yCoord + 1.0625D, this.zCoord + 0.5D + r.nextDouble() * 0.1D - 0.05D,
                            r.nextDouble() * 0.2D - 0.1D, r.nextDouble() * 0.1D + 0.075D, r.nextDouble() * 0.2D - 0.1D);
                }
            }
            if (!w.isRemote && this.active4) {
                if (this.animation4 <= 1) {
                    w.playSoundEffect(this.xCoord + 0.5D, this.yCoord + 1.0D, this.zCoord + 0.5D, WoDBetweenlandsBackport.MODID + ":puffshroom.puff", 0.5F, 0.95F + w.rand.nextFloat() * 0.2F);
                }
                if (this.animation4 == 6) { // (not 1.12) swelling before the puff
                    w.playSoundEffect(this.xCoord + 0.5D, this.yCoord + 1.0D, this.zCoord + 0.5D, "mob.slime.big", 0.6F, 0.45F);
                }
                if (this.animation4 == 10) {
                    // (not 1.12) the burst: a soft pop, a hiss of spores
                    w.playSoundEffect(this.xCoord + 0.5D, this.yCoord + 1.0D, this.zCoord + 0.5D, "fireworks.blast", 0.5F, 0.45F + w.rand.nextFloat() * 0.1F);
                    w.playSoundEffect(this.xCoord + 0.5D, this.yCoord + 1.0D, this.zCoord + 0.5D, "random.fizz", 0.7F, 0.5F);
                    SporeJet jet = new SporeJet(w);
                    jet.setPosition(this.xCoord + 0.5D, this.yCoord + 1.0D, this.zCoord + 0.5D);
                    w.spawnEntityInWorld(jet);
                }
            }
            if (this.active1) {
                if (this.animation1 <= 8) this.animation1++;
                if (this.animation1 > 8) { this.prevAnimation1 = this.animation1 = 8; this.active2 = true; this.active1 = false; }
            }
            if (this.active2) {
                if (this.animation2 <= 8) this.animation2++;
                if (this.animation2 == 8) this.active3 = true;
                if (this.animation2 > 8) { this.prevAnimation2 = this.animation2 = 8; this.active2 = false; }
            }
            if (this.active3) {
                if (this.animation3 <= 8) this.animation3++;
                if (this.animation3 > 8) { this.prevAnimation3 = this.animation3 = 8; this.active3 = false; this.active4 = true; }
            }
            if (this.active4) {
                if (this.animation4 <= 12) this.animation4++;
                if (this.animation4 > 12) { this.prevAnimation4 = this.animation4 = 12; this.active4 = false; }
            }
            if (this.pause && this.animation4 >= 12) {
                if (this.pauseCount > 0) this.pauseCount--;
                if (this.pauseCount <= 0) { this.pause = false; this.pauseCount = 30; this.active5 = true; }
            }
            if (this.active5) {
                this.prevAnimation4 = this.animation4 = 0;
                if (this.animation1 >= 0) this.animation3--;
                if (this.animation3 <= 0) this.animation2--;
                if (this.animation2 <= 0) this.animation1--;
                if (this.animation3 <= 0) this.prevAnimation3 = this.animation3 = 0;
                if (this.animation2 <= 0) this.prevAnimation2 = this.animation2 = 0;
                if (this.animation1 <= 0) { this.prevAnimation1 = this.animation1 = 0; this.active5 = false; }
            }
            if (this.cooldown >= 0) this.cooldown--;
            if (this.cooldown < 0) this.cooldown = 0;
            this.renderTicks++;
        }

        private void findEnemy() {
            if (this.active1 || this.animation1 != 0) return;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3))) {
                EntityPlayer p = (EntityPlayer) o;
                if (p.capabilities.isCreativeMode) continue;
                this.active1 = true;
                this.cooldown = 120;
                this.pause = true;
                this.worldObj.markBlockForUpdate(x, y, z); // markBlockForUpdate: the client starts the animation too
                // (not 1.12) the floor cracks open with a wet squelch
                World w = this.worldObj;
                w.playSoundEffect(x + 0.5D, y + 1.0D, z + 0.5D, "dig.gravel", 0.8F, 0.6F + w.rand.nextFloat() * 0.1F);
                w.playSoundEffect(x + 0.5D, y + 1.0D, z + 0.5D, "mob.slime.small", 0.7F, 0.5F + w.rand.nextFloat() * 0.1F);
                return;
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.active1 = n.getBoolean("Active1");
            this.cooldown = n.getInteger("Cooldown");
            this.pause = n.getBoolean("Pause");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setBoolean("Active1", this.active1);
            n.setInteger("Cooldown", this.cooldown);
            n.setBoolean("Pause", this.pause);
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) { this.readFromNBT(pkt.func_148857_g()); }
    }

    // ------------------------------------------------------------------------------------------------ spore jet

    /**
     * 1.12 EntitySporeJet: 1.6 x 3, lives 15 ticks, spore particles; a touched player drops the stack in his hand.
     * Not 1.12: a player without a silk mask also breathes the spores in, once per jet: coughing (hurt sound, hiss),
     * Nausea 8 s, Blindness 2 s, Slowness II 3 s, Weakness 5 s, a puff of spores at the face.
     */
    public static class SporeJet extends Entity {
        private final java.util.Set<EntityPlayer> inhaled = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<EntityPlayer, Boolean>());

        public SporeJet(World w) {
            super(w);
            this.setSize(1.6F, 3.0F); // setSize
            this.noClip = true; // noClip
        }

        @Override
        protected void entityInit() {}

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (!this.worldObj.isRemote && this.ticksExisted > 15) this.setDead();
            if (this.worldObj.isRemote) {
                for (int i = 0; i < 6; i++) {
                    double px = this.posX + (this.rand.nextDouble() - 0.5D) * 0.625D, pz = this.posZ + (this.rand.nextDouble() - 0.5D) * 0.625D;
                    this.worldObj.spawnParticle("mobSpell", px, this.posY + this.rand.nextDouble() * 2.0D, pz, 105 / 255.0D, 70 / 255.0D, 40 / 255.0D);
                }
            } else {
                for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox)) {
                    EntityPlayer p = (EntityPlayer) o;
                    if (wod.blbackport.item.ItemSilkMask.isWorn(p) || p.capabilities.isCreativeMode) continue;
                    if (this.inhaled.add(p)) inhale(p);
                    if (p.getCurrentEquippedItem() == null) continue;
                    p.dropOneItem(true); // dropOneItem(true): the whole held stack
                }
            }
        }

        private static void inhale(EntityPlayer p) {
            World w = p.worldObj;
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(9, 160, 0));  // nausea
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(15, 40, 0));  // blindness
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(2, 60, 1));   // slowness II
            p.addPotionEffect(new net.minecraft.potion.PotionEffect(18, 100, 0)); // weakness
            double ey = p.posY + (p instanceof net.minecraft.entity.player.EntityPlayerMP ? p.getEyeHeight() : 0.0D);
            w.playSoundEffect(p.posX, ey, p.posZ, "game.player.hurt", 0.8F, 0.6F + w.rand.nextFloat() * 0.15F);
            w.playSoundEffect(p.posX, ey, p.posZ, "mob.cat.hiss", 0.5F, 0.45F);
            if (w instanceof net.minecraft.world.WorldServer) {
                for (int i = 0; i < 12; i++) {
                    ((net.minecraft.world.WorldServer) w).func_147487_a("mobSpell", p.posX + (w.rand.nextDouble() - 0.5D) * 0.8D, ey + (w.rand.nextDouble() - 0.5D) * 0.6D,
                            p.posZ + (w.rand.nextDouble() - 0.5D) * 0.8D, 0, 105 / 255.0D, 70 / 255.0D, 40 / 255.0D, 1.0D);
                }
            }
        }

        @Override
        public boolean attackEntityFrom(net.minecraft.util.DamageSource s, float a) { return false; }

        @Override
        protected void readEntityFromNBT(NBTTagCompound n) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound n) {}
    }

    // ------------------------------------------------------------------------------------------------ render

    @SideOnly(Side.CLIENT)
    public static class Renderer extends TileEntitySpecialRenderer {
        private final ModelPuffshroom model = new ModelPuffshroom();

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof Tile)) return;
            Tile t = (Tile) te;
            if (t.animation1 == 0 && t.prevAnimation1 == 0) return; // the mushroom is out only while active (1.12)
            this.bindTexture(TEXTURE);
            GL11.glPushMatrix();
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glTranslated(x + 0.5D, y + 1.89D, z + 0.5D);
            GL11.glScalef(1, -1, -1);
            this.model.render(t.prevAnimation1 + (t.animation1 - t.prevAnimation1) * pt, t.prevAnimation2 + (t.animation2 - t.prevAnimation2) * pt,
                    t.prevAnimation3 + (t.animation3 - t.prevAnimation3) * pt, t.prevAnimation4 + (t.animation4 - t.prevAnimation4) * pt,
                    t.prevRenderTicks + (t.renderTicks - t.prevRenderTicks) * pt, t.active1);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }
    }
}
