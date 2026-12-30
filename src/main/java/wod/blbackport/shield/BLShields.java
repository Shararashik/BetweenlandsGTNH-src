package wod.blbackport.shield;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric;

/**
 * Stage 3: the Betweenlands 1.12 shields, with Battlegear 2 or Backhand loaded (OffhandShields; BG2 first). Stats and perks by
 * the author (2026-11-14), the 1.12 recipes in the vanilla workbench (WoD pack recipes go to WoDCompat).
 * Living Weedwood (needs the Spirit Tree mask) waits for the Spirit Tree.
 */
public final class BLShields {

    public static final List<ItemBLShield> ALL = new ArrayList<ItemBLShield>();
    public static ItemBLShield livingWeedwood, weedwood, bone, lurkerSkin, dentrothystGreen, dentrothystOrange, dentrothystGreenPolished,
            dentrothystOrangePolished, octine, syrmorite, valonite;

    private static OffhandShields offhand;

    private BLShields() {}

    /** Is there a mod that gives the player an offhand? Without one there are no shields. */
    public static boolean available() {
        return Loader.isModLoaded("battlegear2") || Loader.isModLoaded("backhand");
    }

    /** Shields held up with the use key (Backhand) and not in the Battlegear 2 battle mode. */
    public static boolean usesBackhand() {
        return !Loader.isModLoaded("battlegear2") && Loader.isModLoaded("backhand");
    }

    /** The shield the player is blocking with, or null. */
    public static ItemStack blockingShield(EntityPlayer player) {
        return offhand == null ? null : offhand.blockingShield(player);
    }

    static void clearOffhand(EntityPlayer player, ItemStack stack) {
        offhand.clearOffhand(player, stack);
    }

    public static void playBlockSound(Entity entity, ItemStack shield, float pitch) {
        entity.worldObj.playSoundAtEntity(entity, offhand.blockSound(shield), 1.0F, pitch);
    }

    private static ItemBLShield add(String name, ItemBLShield.Perk perk, float seconds, int durability, float decay, int ench, ItemStack repair) {
        ItemBLShield s = offhand.create(name, perk, seconds, durability, decay, ench, repair);
        GameRegistry.registerItem(s, name);
        ALL.add(s);
        return s;
    }

    /** Recipes needing items registered after the shields: Living Weedwood = animated small mask + weedwood shield (1.12). */
    public static void addLateRecipes() {
        GameRegistry.addShapelessRecipe(new ItemStack(livingWeedwood), new ItemStack(wod.blbackport.WoDBetweenlandsBackport.spiritTreeFaceSmallMaskAnimated), new ItemStack(weedwood));
    }

    public static void register(Object mod, int entityId) {
        try { // by name: each of the two only loads with its mod
            offhand = (OffhandShields) Class.forName("wod.blbackport.shield." + (usesBackhand() ? "BackhandShields" : "Battlegear2Shields")).newInstance();
        } catch (Exception e) {
            throw new RuntimeException("[WoDBLBackport] Shields", e);
        }
        ItemStack rope = ItemGeneric.createStack(EnumItemGeneric.SWAMP_REED_ROPE, 1);
        ItemStack stick = ItemGeneric.createStack(EnumItemGeneric.WEEDWOOD_STICK, 1);
        ItemStack lurker = ItemGeneric.createStack(EnumItemGeneric.LURKER_SKIN, 1);
        ItemStack octineIngot = ItemGeneric.createStack(EnumItemGeneric.OCTINE_INGOT, 1);
        ItemStack syrmoriteIngot = ItemGeneric.createStack(EnumItemGeneric.SYRMORITE_INGOT, 1);
        ItemStack valoniteShard = ItemGeneric.createStack(EnumItemGeneric.VALONITE_SHARD, 1);
        ItemStack slimyBone = ItemGeneric.createStack(EnumItemGeneric.SLIMY_BONE, 1);
        ItemStack log = new ItemStack(BLBlockRegistry.weedwoodLog, 1, 32767);
        ItemStack green = new ItemStack(BLBlockRegistry.dentrothyst, 1, 0), orange = new ItemStack(BLBlockRegistry.dentrothyst, 1, 1);
        ItemStack greenPolished = new ItemStack(BLBlockRegistry.polishedDentrothyst1), orangePolished = new ItemStack(BLBlockRegistry.polishedDentrothyst2);

        // name, perk, block seconds, durability, stamina per damage point, enchantability, repair item
        weedwood = add("weedwood_shield", ItemBLShield.Perk.NONE, 1.5F, 60, 0.05F, 15, log);
        // Living Weedwood (author, 2026-11-15): long block time, but lets part of the damage through (ShieldEvents.LIVING_PASS)
        livingWeedwood = add("living_weedwood_shield", ItemBLShield.Perk.LIVING, 9.0F, 150, 0.045F, 15, log);
        bone = add("bone_shield", ItemBLShield.Perk.NONE, 2.0F, 80, 0.05F, 12, new ItemStack(BLBlockRegistry.betweenstone));
        lurkerSkin = add("lurker_skin_shield", ItemBLShield.Perk.RAFT, 2.5F, 100, 0.05F, 12, lurker);
        dentrothystGreen = add("dentrothyst_shield_green", ItemBLShield.Perk.SPLASH, 5.0F, 100, 0.05F, 15, green);
        dentrothystOrange = add("dentrothyst_shield_orange", ItemBLShield.Perk.SPLASH, 5.0F, 100, 0.05F, 15, orange);
        dentrothystGreenPolished = add("dentrothyst_shield_green_polished", ItemBLShield.Perk.SPLASH, 5.0F, 100, 0.05F, 15, greenPolished);
        dentrothystOrangePolished = add("dentrothyst_shield_orange_polished", ItemBLShield.Perk.SPLASH, 5.0F, 100, 0.05F, 15, orangePolished);
        syrmorite = add("syrmorite_shield", ItemBLShield.Perk.CHARGE, 3.5F, 100, 0.04F, 25, syrmoriteIngot);
        octine = add("octine_shield", ItemBLShield.Perk.FIRE, 4.0F, 160, 0.04F, 12, octineIngot);
        valonite = add("valonite_shield", ItemBLShield.Perk.REFLECT, 5.5F, 350, 0.035F, 14, valoniteShard);

        GameRegistry.addShapedRecipe(new ItemStack(weedwood), "#I#", "###", " # ", '#', log, 'I', rope);
        GameRegistry.addShapedRecipe(new ItemStack(bone), "#I#", "###", " # ", '#', slimyBone, 'I', rope);
        GameRegistry.addShapedRecipe(new ItemStack(dentrothystGreen), "XIX", "XXX", " X ", 'X', green, 'I', stick);
        GameRegistry.addShapedRecipe(new ItemStack(dentrothystOrange), "XIX", "XXX", " X ", 'X', orange, 'I', stick);
        GameRegistry.addShapedRecipe(new ItemStack(dentrothystGreenPolished), "XIX", "XXX", " X ", 'X', greenPolished, 'I', stick);
        GameRegistry.addShapedRecipe(new ItemStack(dentrothystOrangePolished), "XIX", "XXX", " X ", 'X', orangePolished, 'I', stick);
        GameRegistry.addShapedRecipe(new ItemStack(lurkerSkin), "XIX", "XXX", " X ", 'X', lurker, 'I', stick);
        GameRegistry.addShapedRecipe(new ItemStack(octine), "###", "###", " # ", '#', octineIngot);
        GameRegistry.addShapedRecipe(new ItemStack(syrmorite), "###", "###", " # ", '#', syrmoriteIngot);
        GameRegistry.addShapedRecipe(new ItemStack(valonite), "#I#", "###", " # ", '#', valoniteShard, 'I', new ItemStack(BLBlockRegistry.pitstone));

        EntityRegistry.registerModEntity(EntityLurkerSkinRaft.class, "lurkerSkinRaft", entityId, mod, 80, 3, true);
        ShieldEvents events = new ShieldEvents();
        MinecraftForge.EVENT_BUS.register(events); // LivingAttackEvent, EntityJoinWorldEvent
        FMLCommonHandler.instance().bus().register(events); // WorldTickEvent
        FMLCommonHandler.instance().bus().register(new ShieldCharge());
        offhand.register();
    }
}
