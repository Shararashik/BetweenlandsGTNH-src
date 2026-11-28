package wod.blbackport.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.EnumHelper;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceMask;

/**
 * Port of the 1.12 ItemSpiritTreeFaceMask(Large/Small): helmet of the slimy bone material (head armour 2), no
 * durability, not enchantable, rare, BL specials tab. Worn: the face model on the head (armour texture = the face
 * texture), a bark overlay on the screen in first person (centre square + side strips, 1.12 renderRepeatingOverlay);
 * the large one gives Slowness I while worn (5 ticks, refreshed every tick). Right click on the side of a block hangs it
 * on the wall as an {@link EntitySpiritTreeFaceMask} (32 px large, 16 px small).
 */
public class ItemSpiritTreeFaceMask extends ItemArmor {

    // 1.12 ARMOR_BONE: {1, 3, 5, 2} boots..helmet; 1.7.10 order is helmet..boots
    public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("WODBL_SLIMY_BONE_MASK", 6, new int[]{2, 5, 3, 1}, 0);

    public final boolean large;
    private final String faceTexture, overlay, overlaySide;
    @SideOnly(Side.CLIENT)
    private ModelBiped model;

    public ItemSpiritTreeFaceMask(boolean large) {
        super(MATERIAL, 2, 0);
        this.large = large;
        String n = large ? "large" : "small";
        this.faceTexture = WoDBetweenlandsBackport.MODID + ":textures/entity/spirit_tree_face_" + n + ".png";
        this.overlay = "textures/gui/spirit_tree_face_" + n + "_mask_overlay.png";
        this.overlaySide = "textures/gui/spirit_tree_face_" + n + "_mask_overlay_side.png";
        this.setMaxDamage(0); // setMaxDamage: no durability
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".spiritTreeFace" + (large ? "Large" : "Small") + "Mask");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":spirit_tree_face_" + n + "_mask");
        this.setCreativeTab(thebetweenlands.creativetabs.BLCreativeTabs.specials);
    }

    @Override
    public int getItemEnchantability() { return 0; } // getItemEnchantability

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) { return false; }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    public boolean getIsRepairable(ItemStack a, ItemStack b) { return false; } // getIsRepairable

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return this.faceTexture;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        if (this.model == null) {
            this.model = this.large ? new wod.blbackport.client.model.ModelSpiritTreeFaceMaskLarge(true) : new wod.blbackport.client.model.ModelSpiritTreeFaceMaskSmall(true);
        }
        return this.model;
    }

    @Override
    public void onArmorTick(World world, EntityPlayer player, ItemStack stack) {
        if (this.large) player.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 5, 0, true));
    }

    /** 1.12 onItemUse: hang the mask on the clicked side (not top or bottom). */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        if (side == 0 || side == 1) return false;
        int direction = net.minecraft.util.Direction.facingToDirection[side]; // facingToDirection
        if (!player.canPlayerEdit(x, y, z, side, stack)) return false; // canPlayerEdit
        EntitySpiritTreeFaceMask mask = new EntitySpiritTreeFaceMask(world, x, y, z, direction, this.large);
        if (mask.onValidSurface()) { // onValidSurface
            if (!world.isRemote) {
                world.playSoundEffect(mask.posX, mask.posY, mask.posZ, "dig.wood", 1.0F, 0.8F); // place sound
                world.spawnEntityInWorld(mask);
            }
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHelmetOverlay(ItemStack stack, EntityPlayer player, ScaledResolution res, float pt, boolean hasScreen, int mouseX, int mouseY) {
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        ResourceLocation side = new ResourceLocation(WoDBetweenlandsBackport.MODID, this.overlaySide);
        renderRepeatingOverlay((float) res.getScaledWidth_double(), (float) res.getScaledHeight_double(), new ResourceLocation(WoDBetweenlandsBackport.MODID, this.overlay), side, side);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** 1.12 ItemBLArmor.renderRepeatingOverlay. */
    @SideOnly(Side.CLIENT)
    public static void renderRepeatingOverlay(float width, float height, ResourceLocation overlay, ResourceLocation left, ResourceLocation right) {
        Minecraft mc = Minecraft.getMinecraft();
        Tessellator t = Tessellator.instance;
        mc.getTextureManager().bindTexture(overlay);
        t.startDrawingQuads();
        t.addVertexWithUV(width / 2 - height / 2, height, -90, 0, 1);
        t.addVertexWithUV(width / 2 + height / 2, height, -90, 1, 1);
        t.addVertexWithUV(width / 2 + height / 2, 0, -90, 1, 0);
        t.addVertexWithUV(width / 2 - height / 2, 0, -90, 0, 0);
        t.draw();
        float texWidth = (width / 2 - height / 2) / height;
        mc.getTextureManager().bindTexture(left);
        t.startDrawingQuads();
        t.addVertexWithUV(0, height, -90, 1 - texWidth, 1);
        t.addVertexWithUV(width / 2 - height / 2, height, -90, 1, 1);
        t.addVertexWithUV(width / 2 - height / 2, 0, -90, 1, 0);
        t.addVertexWithUV(0, 0, -90, 1 - texWidth, 0);
        t.draw();
        mc.getTextureManager().bindTexture(right);
        t.startDrawingQuads();
        t.addVertexWithUV(width / 2 + height / 2, height, -90, 0, 1);
        t.addVertexWithUV(width, height, -90, texWidth, 1);
        t.addVertexWithUV(width, 0, -90, texWidth, 0);
        t.addVertexWithUV(width / 2 + height / 2, 0, -90, 0, 0);
        t.draw();
    }
}
