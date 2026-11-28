package thebetweenlands.utils;

import net.minecraft.potion.Potion;
import thebetweenlands.mixins.early.AccessorPotion;

public class PotionHelper
{
	private static boolean init = false;

	/** adds support for 128 different potions, hopefully this doesn't break mods :I **/
	public static void initPotionArray() {
		if(!init) {
			init = true;
			// WoD: Hodgepodge (enlargePotionArray) usually did this already; the array is replaced through a mixin accessor,
			// the old reflection to Field.modifiers is not allowed since Java 12
			if(Potion.potionTypes.length >= 128) return;
			final Potion[] newPotionTypes = new Potion[128];
			System.arraycopy(Potion.potionTypes, 0, newPotionTypes, 0, Potion.potionTypes.length);
			AccessorPotion.thebetweenlands$setPotionTypes(newPotionTypes);
		}
	}
}
