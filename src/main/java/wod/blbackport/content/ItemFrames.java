package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Direction;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 item frames (EntityBLItemFrame, ItemBLItemFrame): a vanilla item frame (holds and turns an item, maps too) drawn
 * with the 1.12 weedwood frame model and a background in one of the 16 dye colours (meta = colour, EnumBLDyeColor).
 * Recipe 1.12: weedwood sticks around, reed rope, silk thread, reed rope in the middle row -> champagne frame; frame +
 * dye -> that colour (the bowl comes back). Breaking drops the frame of its colour.
 */
public final class ItemFrames {

    /** 1.12 EnumBLDyeColor colours (ARGB). */
    public static final int[] COLORS = {-7895067, -8257532, -6568779, -7461039, -1393106, -16724315, -29556, -398388, -14607074,
            -7360707, -14972538, -14587841, -4015904, -5481669, -9825934, -6840933};

    public static Item itemFrame;

    private ItemFrames() {}

    public static void register() {
        itemFrame = new FrameItem();
        GameRegistry.registerItem(itemFrame, "itemFrame");
    }

    public static void recipes() {
        ItemStack stick = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        ItemStack rope = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1);
        GameRegistry.addRecipe(new ItemStack(itemFrame, 1, Dyes.CHAMPAGNE), "SSS", "RTR", "SSS", 'S', stick, 'R', rope, 'T', Silk.silkThread);
        for (int c = 0; c < 16; c++) GameRegistry.addShapelessRecipe(new ItemStack(itemFrame, 1, c), new ItemStack(itemFrame, 1, 32767), Dyes.dye(c));
    }

    public static class FrameItem extends Item {
        @SideOnly(Side.CLIENT)
        private IIcon bg;

        public FrameItem() {
            this.setHasSubtypes(true);
            this.setMaxDamage(0);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".itemFrame");
            this.setTextureName(WoDBetweenlandsBackport.MODID + ":decor/item_frame");
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return "item." + WoDBetweenlandsBackport.MODID + ".itemFrame." + Dyes.NAMES[s.getItemDamage() & 15];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean requiresMultipleRenderPasses() { return true; } // requiresMultipleRenderPasses

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            super.registerIcons(reg);
            this.bg = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/item_frame_bg");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamageForRenderPass(int meta, int pass) { return pass == 0 ? this.bg : this.itemIcon; } // getIconFromDamageForRenderPass

        @Override
        @SideOnly(Side.CLIENT)
        public int getColorFromItemStack(ItemStack s, int pass) { return pass == 0 ? COLORS[s.getItemDamage() & 15] & 0xFFFFFF : 0xFFFFFF; } // getColorFromItemStack

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 16; i++) list.add(new ItemStack(item, 1, i));
        }

        /** Vanilla ItemHangingEntity.onItemUse. */
        @Override
        public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
            if (side == 0 || side == 1) return false;
            int dir = Direction.facingToDirection[side]; // facingToDirection
            if (!player.canPlayerEdit(x, y, z, side, stack)) return false;
            Frame f = new Frame(world, x, y, z, dir, stack.getItemDamage() & 15);
            if (f.onValidSurface()) { // onValidSurface
                if (!world.isRemote) world.spawnEntityInWorld(f);
                stack.stackSize--;
            }
            return true;
        }
    }

    /** The frame entity: vanilla EntityItemFrame plus a colour (DataWatcher 18). */
    public static class Frame extends EntityItemFrame implements IEntityAdditionalSpawnData {
        public Frame(World w) { super(w); }

        public Frame(World w, int x, int y, int z, int dir, int color) {
            super(w, x, y, z, dir);
            this.setColor(color);
        }

        @Override
        protected void entityInit() {
            super.entityInit();
            this.getDataWatcher().addObject(18, Integer.valueOf(Dyes.CHAMPAGNE));
        }

        public int getColor() { return this.getDataWatcher().getWatchableObjectInt(18) & 15; }

        public void setColor(int c) { this.getDataWatcher().updateObject(18, Integer.valueOf(c & 15)); }

        @Override
        public void func_146065_b(Entity breaker, boolean dropFrame) { // drop our frame instead of the vanilla one
            super.func_146065_b(breaker, false);
            if (dropFrame && !(breaker instanceof EntityPlayer && ((EntityPlayer) breaker).capabilities.isCreativeMode)) {
                this.entityDropItem(new ItemStack(itemFrame, 1, this.getColor()), 0.0F);
            }
        }

        @Override
        public ItemStack getPickedResult(net.minecraft.util.MovingObjectPosition target) {
            ItemStack held = this.getDisplayedItem();
            return held != null ? held.copy() : new ItemStack(itemFrame, 1, this.getColor());
        }

        @Override
        public void writeEntityToNBT(NBTTagCompound n) {
            super.writeEntityToNBT(n);
            n.setInteger("Color", this.getColor());
        }

        @Override
        public void readEntityFromNBT(NBTTagCompound n) {
            super.readEntityFromNBT(n);
            if (n.hasKey("Color")) this.setColor(n.getInteger("Color"));
        }

        @Override
        public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {} // keep the wall position

        @Override
        public void writeSpawnData(ByteBuf buf) {
            buf.writeInt(this.field_146063_b);
            buf.writeInt(this.field_146064_c);
            buf.writeInt(this.field_146062_d);
            buf.writeByte(this.hangingDirection);
            buf.writeByte(this.getColor());
        }

        @Override
        public void readSpawnData(ByteBuf buf) {
            this.field_146063_b = buf.readInt();
            this.field_146064_c = buf.readInt();
            this.field_146062_d = buf.readInt();
            this.setDirection(buf.readByte());
            this.setColor(buf.readByte());
        }
    }
}
