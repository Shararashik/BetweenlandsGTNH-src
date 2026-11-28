package thebetweenlands.mixins.early.client;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.entity.player.EntityPlayer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import thebetweenlands.client.perspective.Perspective;

/** WoD: was transformActiveRenderInfo: the vanilla start of updateRenderInfo, then the rotation from the BL perspective. */
@Mixin(value = ActiveRenderInfo.class, priority = 1)
public abstract class MixinActiveRenderInfo {
	@Shadow private static IntBuffer viewport;
	@Shadow private static FloatBuffer modelview;
	@Shadow private static FloatBuffer projection;
	@Shadow private static FloatBuffer objectCoords;
	@Shadow public static float objectX;
	@Shadow public static float objectY;
	@Shadow public static float objectZ;

	/**
	 * @author The Betweenlands
	 * @reason BL perspectives
	 */
	@Overwrite
	public static void updateRenderInfo(EntityPlayer player, boolean inverted) {
		GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelview);
		GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
		GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);
		float f = (float) ((viewport.get(0) + viewport.get(2)) / 2);
		float f1 = (float) ((viewport.get(1) + viewport.get(3)) / 2);
		GLU.gluUnProject(f, f1, 0.0F, modelview, projection, viewport, objectCoords);
		objectX = objectCoords.get(0);
		objectY = objectCoords.get(1);
		objectZ = objectCoords.get(2);
		Perspective.updateRenderInfo(f, f1, modelview, projection, viewport, objectCoords);
	}
}
