package wod.blbackport.shield;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.shield.ModelBoneShield;
import wod.blbackport.client.model.shield.ModelDentrothystShield;
import wod.blbackport.client.model.shield.ModelLurkerSkinShield;
import wod.blbackport.client.model.shield.ModelOctineShield;
import wod.blbackport.client.model.shield.ModelSyrmoriteShield;
import wod.blbackport.client.model.shield.ModelValoniteShield;
import wod.blbackport.client.model.shield.ModelWeedwoodShield;

@SideOnly(Side.CLIENT)
public final class BLShieldsClient {

    private BLShieldsClient() {}

    private static void renderer(ItemBLShield shield, ModelBase model) {
        MinecraftForgeClient.registerItemRenderer(shield, new ShieldItemRenderer(model,
                new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/items/shields/" + shield.name + ".png")));
    }

    public static void register() {
        renderer(BLShields.weedwood, new ModelWeedwoodShield());
        MinecraftForgeClient.registerItemRenderer(BLShields.livingWeedwood, new ShieldItemRenderer(new ModelWeedwoodShield(),
                new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/items/shields/weedwood_shield.png")).withFace());
        renderer(BLShields.bone, new ModelBoneShield());
        renderer(BLShields.lurkerSkin, new ModelLurkerSkinShield());
        renderer(BLShields.dentrothystGreen, new ModelDentrothystShield());
        renderer(BLShields.dentrothystOrange, new ModelDentrothystShield());
        renderer(BLShields.dentrothystGreenPolished, new ModelDentrothystShield());
        renderer(BLShields.dentrothystOrangePolished, new ModelDentrothystShield());
        renderer(BLShields.octine, new ModelOctineShield());
        renderer(BLShields.syrmorite, new ModelSyrmoriteShield());
        renderer(BLShields.valonite, new ModelValoniteShield());
        RenderingRegistry.registerEntityRenderingHandler(EntityLurkerSkinRaft.class, new RenderLurkerSkinRaft());
        MinecraftForge.EVENT_BUS.register(new ShieldCharge.Fov());
        if (BLShields.usesBackhand()) MinecraftForge.EVENT_BUS.register(new BackhandShieldsClient());
    }
}
