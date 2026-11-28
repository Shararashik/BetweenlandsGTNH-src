package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import wod.blbackport.client.model.block.*;
import wod.blbackport.util.PosRandom;

/** The baked 1.12 block models of the submod (built once, lazily, on the client). */
@SideOnly(Side.CLIENT)
public final class BlockModels {

    private static BakedBlockModel[] pebblePiles;
    private static BakedBlockModel[] urns;
    private static BakedBlockModel[] barnacles;
    private static BakedBlockModel[][] simulacra;

    private BlockModels() {
    }

    public static void init() {
        pebblePile(0);
        urn(0);
        barnacle(0);
        simulacrum(0, 0);
    }

    /** Growth stage 0..3 (1.12 barnacle_1..4, 16x16 sheets). */
    public static BakedBlockModel barnacle(int stage) {
        if (barnacles == null) {
            barnacles = new BakedBlockModel[]{new BakedBlockModel(new ModelBarnacle1(), 1.0F), new BakedBlockModel(new ModelBarnacle2(), 1.0F),
                    new BakedBlockModel(new ModelBarnacle3(), 1.0F), new BakedBlockModel(new ModelBarnacle4(), 1.0F)};
        }
        return barnacles[stage & 3];
    }

    /** Meta = 1.12 EnumPileType ordinal: ONE..FOUR, ONE_PLANT..FOUR_PLANT. */
    public static BakedBlockModel pebblePile(int meta) {
        if (pebblePiles == null) {
            pebblePiles = new BakedBlockModel[]{
                    new BakedBlockModel(new ModelPebblePile1(), 1.0F), new BakedBlockModel(new ModelPebblePile2(), 1.0F),
                    new BakedBlockModel(new ModelPebblePile3(), 1.0F), new BakedBlockModel(new ModelPebblePile4(), 1.0F),
                    new BakedBlockModel(new ModelPebblePile1Plants(), 1.0F), new BakedBlockModel(new ModelPebblePile2Plants(), 1.0F),
                    new BakedBlockModel(new ModelPebblePile3Plants(), 1.0F), new BakedBlockModel(new ModelPebblePile4Plants(), 1.0F)};
        }
        return pebblePiles[meta & 7];
    }

    /** Variant 0..2; the 64x32 sheets are stored padded to 64x64 sprites, hence vScale 0.5. */
    public static BakedBlockModel urn(int variant) {
        if (urns == null) {
            urns = new BakedBlockModel[]{new BakedBlockModel(new ModelLootUrn1(), 0.5F),
                    new BakedBlockModel(new ModelLootUrn2(), 0.5F), new BakedBlockModel(new ModelLootUrn3(), 0.5F)};
        }
        return urns[Math.min(variant, 2)];
    }

    /** kind 0 Deepman, 1 Lake Cavern, 2 Rootman; variant 0..2 (models carry the real texture sizes). */
    public static BakedBlockModel simulacrum(int kind, int variant) {
        if (simulacra == null) {
            simulacra = new BakedBlockModel[][]{
                    {new BakedBlockModel(new ModelSimulacrumDeepman1(), 1.0F), new BakedBlockModel(new ModelSimulacrumDeepman2(), 1.0F),
                            new BakedBlockModel(new ModelSimulacrumDeepman3(), 1.0F)},
                    {new BakedBlockModel(new ModelSimulacrumLakeCavern1(), 1.0F), new BakedBlockModel(new ModelSimulacrumLakeCavern2(), 1.0F),
                            new BakedBlockModel(new ModelSimulacrumLakeCavern3(), 1.0F)},
                    {new BakedBlockModel(new ModelSimulacrumRootman1(), 1.0F), new BakedBlockModel(new ModelSimulacrumRootman2(), 1.0F),
                            new BakedBlockModel(new ModelSimulacrumRootman3(), 1.0F)}};
        }
        return simulacra[Math.min(kind, 2)][Math.min(variant, 2)];
    }

    /** The 1.12 blockstates list four equally weighted y rotations (0, 90, 180, 270) per pile type. */
    public static float randomQuarterTurn(int x, int y, int z) {
        return PosRandom.weighted(x, y, z, 4) * 90.0F;
    }
}
