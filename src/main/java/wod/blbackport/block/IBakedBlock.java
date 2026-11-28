package wod.blbackport.block;

import net.minecraft.world.IBlockAccess;

/**
 * A block drawn by BakedBlockRenderer from a 1.12 Java model (ModelFromModelBase). The methods are only called on the
 * client; implementations mark them @SideOnly(Side.CLIENT).
 */
public interface IBakedBlock {

    /** Draws the block into the chunk (Tessellator.instance is drawing); false = nothing drawn. */
    boolean renderBaked(IBlockAccess world, int x, int y, int z, int meta, int light);

    /** Draws the item (own draw call, centred on the origin). */
    void renderBakedInventory(int meta);
}
