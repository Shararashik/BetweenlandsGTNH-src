package thebetweenlands.mixins.early.client;

import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** WoD: replaces the reflection to Field.modifiers (not allowed since Java 12) used to swap the sound registry. */
@Mixin(SoundHandler.class)
public interface AccessorSoundHandler {
	@Mutable
	@Accessor("sndRegistry")
	void thebetweenlands$setSndRegistry(SoundRegistry registry);
}
