package wod.blbackport.item;

import com.google.common.collect.Multimap;
import cpw.mods.fml.relauncher.Side;
import mods.battlegear2.api.PlayerEventChild;
import mods.battlegear2.api.weapons.Attributes;
import mods.battlegear2.api.weapons.IBattlegearWeapon;
import mods.battlegear2.api.weapons.IPenetrateWeapon;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * The ancient battle axe with Battlegear 2 (registered instead of ItemAncientBattleAxe when BG2 is loaded): a waraxe as
 * the BG2 OneHandedWeapon/ItemWaraxe (one-handed, can be wielded in the offhand and in both hands, hangs at the hip),
 * armour penetration 5 (the BG2 diamond waraxe: 4) through the BG2 attribute armourPenetrate.
 */
public class ItemAncientBattleAxeBG2 extends ItemAncientBattleAxe implements IBattlegearWeapon, IPenetrateWeapon {

    public static final int PENETRATION = 5;

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public Multimap getItemAttributeModifiers() {
        Multimap map = super.getItemAttributeModifiers();
        map.put(Attributes.armourPenetrate.getAttributeUnlocalizedName(), new AttributeModifier(Attributes.penetrateArmourUUID, "Attack Modifier", PENETRATION, 0));
        return map;
    }

    @Override
    public int getPenetratingPower(ItemStack stack) { return PENETRATION; }

    @Override
    public boolean allowOffhand(ItemStack mainhand, ItemStack offhand) { return true; }

    @Override
    public boolean isOffhandHandDual(ItemStack stack) { return true; }

    @Override
    public boolean sheatheOnBack(ItemStack stack) { return false; }

    @Override
    public boolean offhandAttackEntity(PlayerEventChild.OffhandAttackEvent event, ItemStack mainhand, ItemStack offhand) { return true; }

    @Override
    public boolean offhandClickAir(PlayerInteractEvent event, ItemStack mainhand, ItemStack offhand) { return true; }

    @Override
    public boolean offhandClickBlock(PlayerInteractEvent event, ItemStack mainhand, ItemStack offhand) { return true; }

    @Override
    public void performPassiveEffects(Side side, ItemStack mainhand, ItemStack offhand) { }
}
