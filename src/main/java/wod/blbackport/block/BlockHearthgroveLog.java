package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockHearthgroveLog: meta & 1 = tarred. Fuel 800 ticks, tarred 4800 (1.12 FuelHandler). The vanilla furnace
 * gives every Material.wood block 300 ticks before it asks fuel handlers, so the log has its own burnable material
 * that behaves like wood otherwise (axe, flammable). Particles as in 1.12: embers on free sides, bubbles in water
 * next to it, steam where the water is one block lower.
 */
public class BlockHearthgroveLog extends BlockBackportLog {

    public static final Material HEARTHGROVE_WOOD = new Material(MapColor.woodColor) { // woodColor
        {
            this.setBurning(); // setBurning
        }
    };

    @SideOnly(Side.CLIENT)
    private IIcon side, tarredSide, top;

    public BlockHearthgroveLog() {
        super(HEARTHGROVE_WOOD, "hearthgroveLog");
    }

    public static boolean isTarred(int meta) {
        return (meta & 1) != 0;
    }

    @Override
    protected int[] types() {
        return new int[]{0, 1};
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.side = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":hearthgrove/log");
        this.tarredSide = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":hearthgrove/log_tarred");
        this.top = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":hearthgrove/log_top");
        this.blockIcon = this.side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getSideIcon(int type) {
        return isTarred(type) ? this.tarredSide : this.side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected IIcon getTopIcon(int type) {
        return this.top;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) { // randomDisplayTick
        boolean hasWater = false;
        int[][] dirs = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};
        for (int[] d : dirs) {
            Block side = world.getBlock(x + d[0], y, z + d[1]);
            Block below = world.getBlock(x + d[0], y - 1, z + d[1]);
            if (below.getMaterial() == Material.water && side.getMaterial() != Material.water && rand.nextInt(8) == 0) {
                for (int i = 0; i < 5; i++) {
                    world.spawnParticle("explode", edge(x, d[0], 1.05F, rand), y - 0.1, edge(z, d[1], 1.05F, rand), 0, 0.02, 0); // steam
                }
            }
            if (side.getMaterial() == Material.water) {
                if (rand.nextInt(8) == 0) {
                    for (int i = 0; i < 5; i++) {
                        world.spawnParticle("bubble", edge(x, d[0], 1.1F, rand), y + rand.nextFloat(), edge(z, d[1], 1.1F, rand), 0, 0, 0);
                    }
                }
                hasWater = true;
            }
        }
        if (!hasWater) {
            for (int[] d : dirs) {
                if (rand.nextFloat() < 0.04F && !world.getBlock(x + d[0], y, z + d[1]).isOpaqueCube()) {
                    // 1.12 BLParticles.EMBER_1..3: small orange sparks
                    world.spawnParticle("reddust", edge(x, d[0], 1.05F, rand), y + rand.nextFloat(), edge(z, d[1], 1.05F, rand),
                            1.0, 0.45, 0.05);
                }
            }
        }
    }

    private static double edge(int base, int dir, float out, Random rand) {
        return base + (dir > 0 ? out : dir == 0 ? rand.nextFloat() : 1.0F - out);
    }
}
