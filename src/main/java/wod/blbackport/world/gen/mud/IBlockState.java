package wod.blbackport.world.gen.mud;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;

/**
 * Block + metadata standing in for the 1.12 IBlockState in the ported generator. Each state knows how its block keeps
 * the properties the generator sets (`facing`, `half`, `top`, `lit`, `flipped`), and turns them into 1.7.10 metadata:
 * <ul>
 * <li>STAIRS: vanilla / BL stairs, facing E 0, W 1, S 2, N 3 (1.12 meta = 5 - index), | 4 upside down;</li>
 * <li>SLAB: | 8 upper half;</li>
 * <li>HORIZONTAL: horizontal index S 0, W 1, N 2, E 3 in bits 0..1, flags (lit, top) in bit 2 (wall candle, support
 * beam, climbable bricks, alcove, edge plants);</li>
 * <li>URN: variant << 2 | horizontal index;</li>
 * <li>FACING6: 1.12 EnumFacing index 0..5 (spike traps, rune doors, combination, chests, shelves);</li>
 * <li>POT_CANDLE: lit = 1;</li>
 * <li>WALL_PLANT: BL wallPlants, base meta + ForgeDirection side;</li>
 * <li>PLAIN: properties ignored.</li>
 * </ul>
 * equals/hashCode on block and meta (the 1.12 code compares states and keys maps by them).
 */
public final class IBlockState {

    public enum Kind { PLAIN, STAIRS, SLAB, HORIZONTAL, URN, FACING6, POT_CANDLE, WALL_PLANT }

    public static final IBlockState AIR = new IBlockState(Blocks.air, 0, Kind.PLAIN);

    public final Block block;
    public final int meta;
    public final Kind kind;

    public IBlockState(Block block, int meta, Kind kind) {
        this.block = block == null ? Blocks.air : block;
        this.meta = meta;
        this.kind = kind;
    }

    public static IBlockState of(Block b) { return new IBlockState(b, 0, Kind.PLAIN); }
    public static IBlockState of(Block b, int meta) { return new IBlockState(b, meta, Kind.PLAIN); }
    public static IBlockState of(Block b, int meta, Kind kind) { return new IBlockState(b, meta, kind); }

    public Block getBlock() { return this.block; }
    public int getMeta() { return this.meta; }

    private IBlockState meta(int m) { return new IBlockState(this.block, m, this.kind); }

    public IBlockState facing(EnumFacing f) {
        switch (this.kind) {
            case STAIRS: return f.isHorizontal() ? this.meta((this.meta & 4) | ((5 - f.getIndex()) & 3)) : this;
            case HORIZONTAL: return f.isHorizontal() ? this.meta((this.meta & ~3) | f.getHorizontalIndex()) : this;
            case URN: return f.isHorizontal() ? this.meta((this.meta & ~3) | f.getHorizontalIndex()) : this;
            case FACING6: return this.meta(f.getIndex());
            case WALL_PLANT: return this.meta((this.meta >= 8 ? 8 : 2) + f.getIndex()); // moss 2 + side, lichen 8 + side
            default: return this;
        }
    }

    /** Stairs and slabs: upper half / upside down. */
    public IBlockState half(boolean top) {
        switch (this.kind) {
            case STAIRS: return this.meta(top ? this.meta | 4 : this.meta & ~4);
            case SLAB: return this.meta(top ? this.meta | 8 : this.meta & ~8);
            default: return this;
        }
    }

    public IBlockState half(EnumHalf h) { return this.half(h == EnumHalf.TOP); }

    public IBlockState half(EnumBlockHalfBL h) { return this.half(h == EnumBlockHalfBL.TOP); }

    public IBlockState top(boolean top) { return this.kind == Kind.HORIZONTAL ? this.meta(top ? this.meta | 4 : this.meta & ~4) : this; }

    public IBlockState lit(boolean lit) {
        if (this.kind == Kind.POT_CANDLE) return this.meta(lit ? 1 : 0);
        if (this.kind == Kind.HORIZONTAL) return this.meta(lit ? this.meta | 4 : this.meta & ~4);
        return this;
    }

    public IBlockState flipped(boolean b) { return this; }

    public boolean isAir() { return this.block == Blocks.air; }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof IBlockState)) return false;
        IBlockState s = (IBlockState) o;
        return s.block == this.block && s.meta == this.meta;
    }

    @Override
    public int hashCode() { return System.identityHashCode(this.block) * 31 + this.meta; }

    @Override
    public String toString() { return Block.blockRegistry.getNameForObject(this.block) + ":" + this.meta; }
}
