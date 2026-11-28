package thebetweenlands.mixins.early;

import net.minecraft.potion.Potion;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** WoD: replaces the reflection to Field.modifiers (not allowed since Java 12) used to enlarge Potion.potionTypes. */
@Mixin(Potion.class)
public interface AccessorPotion {
	@Mutable
	@Accessor("potionTypes")
	static void thebetweenlands$setPotionTypes(Potion[] types) {
		throw new AssertionError();
	}
}
