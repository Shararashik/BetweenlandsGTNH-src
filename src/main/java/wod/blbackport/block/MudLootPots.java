package wod.blbackport.block;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.container.BlockTarLootPot1;
import thebetweenlands.blocks.container.BlockTarLootPot2;
import thebetweenlands.blocks.container.BlockTarLootPot3;
import thebetweenlands.tileentities.TileEntityTarLootPot1;
import thebetweenlands.tileentities.TileEntityTarLootPot2;
import thebetweenlands.tileentities.TileEntityTarLootPot3;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Sludge Worm Dungeon mud loot pots (1.12 BlockMudLootPot, variants 1..3). In 1.12 they are the "sunken" loot pots
 * with the mud textures; BL 1.7.10 has the same pots as its tar loot pots (ModelTarLootPot1..3, 128x64 textures with the
 * same layout), so the mud pots are those blocks and tiles with the 1.12 mud textures (`textures/blocks/mud_dungeon/
 * mud_loot_pot_N.png`): 3 slots, right click puts the held item in / takes it out, broken: the contents drop, no pot,
 * hardness 15 (BL 1.7.10 tar pot behaviour). The dungeon generator fills them with loot (part 3). Facing = meta 2..5.
 */
public final class MudLootPots {

    public static Block pot1, pot2, pot3;

    private MudLootPots() {}

    public static class Pot1 extends BlockTarLootPot1 {
        public Pot1() { this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudLootPot1"); }
        @Override public TileEntity createNewTileEntity(World w, int meta) { return new Tile1(); }
        @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister r) { this.blockIcon = r.registerIcon("thebetweenlands:mudBrick"); }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }
    }

    public static class Pot2 extends BlockTarLootPot2 {
        public Pot2() { this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudLootPot2"); }
        @Override public TileEntity createNewTileEntity(World w, int meta) { return new Tile2(); }
        @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister r) { this.blockIcon = r.registerIcon("thebetweenlands:mudBrick"); }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }
    }

    public static class Pot3 extends BlockTarLootPot3 {
        public Pot3() { this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudLootPot3"); }
        @Override public TileEntity createNewTileEntity(World w, int meta) { return new Tile3(); }
        @Override @SideOnly(Side.CLIENT) public void registerBlockIcons(IIconRegister r) { this.blockIcon = r.registerIcon("thebetweenlands:mudBrick"); }
        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }
    }

    public static class Tile1 extends TileEntityTarLootPot1 { }

    public static class Tile2 extends TileEntityTarLootPot2 { }

    public static class Tile3 extends TileEntityTarLootPot3 { }

    public static void register() {
        pot1 = GameRegistry.registerBlock(new Pot1(), "mudLootPot1");
        pot2 = GameRegistry.registerBlock(new Pot2(), "mudLootPot2");
        pot3 = GameRegistry.registerBlock(new Pot3(), "mudLootPot3");
        GameRegistry.registerTileEntity(Tile1.class, WoDBetweenlandsBackport.MODID + ":mudLootPot1");
        GameRegistry.registerTileEntity(Tile2.class, WoDBetweenlandsBackport.MODID + ":mudLootPot2");
        GameRegistry.registerTileEntity(Tile3.class, WoDBetweenlandsBackport.MODID + ":mudLootPot3");
    }

    @SideOnly(Side.CLIENT)
    public static void registerClient() {
        ModelBase[] models = {new thebetweenlands.client.model.block.ModelTarLootPot1(), new thebetweenlands.client.model.block.ModelTarLootPot2(),
                new thebetweenlands.client.model.block.ModelTarLootPot3()};
        Class<?>[] tiles = {Tile1.class, Tile2.class, Tile3.class};
        Block[] blocks = {pot1, pot2, pot3};
        for (int i = 0; i < 3; i++) {
            ResourceLocation tex = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/mud_dungeon/mud_loot_pot_" + (i + 1) + ".png");
            Renderer r = new Renderer(models[i], tex);
            @SuppressWarnings("unchecked")
            Class<? extends TileEntity> c = (Class<? extends TileEntity>) tiles[i];
            ClientRegistry.bindTileEntitySpecialRenderer(c, r);
            MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(blocks[i]), r);
        }
    }

    /** Tile and item renderer (BL 1.7.10 TileEntityTarLootPotNRenderer with another texture). */
    @SideOnly(Side.CLIENT)
    public static class Renderer extends TileEntitySpecialRenderer implements IItemRenderer {
        private final ModelBase model;
        private final ResourceLocation texture;

        Renderer(ModelBase model, ResourceLocation texture) {
            this.model = model;
            this.texture = texture;
        }

        private void draw() {
            if (this.model instanceof thebetweenlands.client.model.block.ModelTarLootPot1) ((thebetweenlands.client.model.block.ModelTarLootPot1) this.model).render();
            else if (this.model instanceof thebetweenlands.client.model.block.ModelTarLootPot2) ((thebetweenlands.client.model.block.ModelTarLootPot2) this.model).render();
            else ((thebetweenlands.client.model.block.ModelTarLootPot3) this.model).render();
        }

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            this.bindTexture(this.texture);
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y + 1.5D, z + 0.5D);
            GL11.glScalef(-1, -1, 1);
            switch (te.getBlockMetadata()) {
                case 2: GL11.glRotatef(180, 0, 1, 0); break;
                case 4: GL11.glRotatef(90, 0, 1, 0); break;
                case 5: GL11.glRotatef(-90, 0, 1, 0); break;
                default: break;
            }
            this.draw();
            GL11.glPopMatrix();
        }

        @Override
        public boolean handleRenderType(ItemStack item, ItemRenderType type) { return true; }

        @Override
        public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) { return true; }

        @Override
        public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
            Minecraft.getMinecraft().getTextureManager().bindTexture(this.texture);
            GL11.glPushMatrix();
            switch (type) {
                case EQUIPPED:
                case EQUIPPED_FIRST_PERSON: GL11.glTranslatef(0.5F, 1.5F, 0.5F); break;
                case INVENTORY: GL11.glTranslatef(0.0F, 0.9F, 0.0F); break;
                default: GL11.glTranslatef(0.0F, 1.0F, 0.0F); break;
            }
            GL11.glScalef(-1, -1, 1);
            GL11.glRotatef(180, 0, 1, 0);
            this.draw();
            GL11.glPopMatrix();
        }
    }
}
