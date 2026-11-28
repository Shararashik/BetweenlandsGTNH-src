package thebetweenlands.client.render;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.ThreadDownloadImageData;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import org.apache.commons.io.IOUtils;

import thebetweenlands.lib.ModInfo;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.google.common.cache.RemovalListener;
import com.google.common.cache.RemovalNotification;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;

import cpw.mods.fml.common.ObfuscationReflectionHelper;

public final class PlayerLimbPreMirrorer {
	private static final LoadingCache<AbstractClientPlayer, ResourceLocation> PRE_MIRRORED_SKINS = CacheBuilder.newBuilder()
		.weakKeys()
		.maximumSize(2622)
		.expireAfterAccess(20, TimeUnit.MINUTES)
		.removalListener(new RemovalListener<AbstractClientPlayer, ResourceLocation>() {
			@Override
			public void onRemoval(RemovalNotification<AbstractClientPlayer, ResourceLocation> notification) {
				Minecraft.getMinecraft().getTextureManager().deleteTexture(notification.getValue());
			}
		})
		.build(
			new CacheLoader<AbstractClientPlayer, ResourceLocation>() {
				@Override
				public ResourceLocation load(AbstractClientPlayer key) throws Exception {
					final BufferedImage image = getPlayerSkinImage(key);
					if (image == null) {
						// WoD: not cached, the skin may not be loaded yet (it was Steve for the whole session before)
						throw new IllegalStateException("skin not ready");
					}
					ResourceLocation resourceLocation = createResourceLocation(key);
					Minecraft.getMinecraft().getTextureManager().loadTexture(resourceLocation, new ITextureObject() {
						private int textureId;

						@Override
						public void loadTexture(IResourceManager resourceManager) throws IOException {
							BufferedImage adjusted = new BufferedImage(TEXTURE_SIZE, TEXTURE_SIZE, BufferedImage.TYPE_INT_ARGB);
							Graphics2D g = adjusted.createGraphics();
							g.drawImage(image, 0, 0, null);
							int[] pixels = ((DataBufferInt) adjusted.getRaster().getDataBuffer()).getData();
							// leg
							mirrorLimb(pixels, 0, 16, 16, 48);
							// arm
							mirrorLimb(pixels, 40, 16, 32, 48);
							textureId = TextureUtil.glGenTextures();
							TextureUtil.uploadTextureImage(textureId, adjusted);
						}

						@Override
						public int getGlTextureId() {
							return textureId;
						}
					});
					return resourceLocation;
				}
			}
		);

	private static final ResourceLocation STEVE_PRE_MIRRORED = new ResourceLocation(ModInfo.ID, "textures/entity/steve_mirror_adjusted.png");

	private static final int TEXTURE_SIZE = 64;

	private PlayerLimbPreMirrorer() {}

	/** WoD: players whose skin could not be read yet, and when to try again (ms). */
	private static final java.util.Map<AbstractClientPlayer, Long> RETRY = new java.util.WeakHashMap<AbstractClientPlayer, Long>();

	public static ResourceLocation getPlayerSkin(AbstractClientPlayer player) {
		ResourceLocation cached = PRE_MIRRORED_SKINS.getIfPresent(player);
		if (cached != null) return cached;
		Long retry = RETRY.get(player);
		if (retry != null && System.currentTimeMillis() < retry) return STEVE_PRE_MIRRORED;
		try {
			return PRE_MIRRORED_SKINS.get(player);
		} catch (Exception e) {
			RETRY.put(player, System.currentTimeMillis() + 2000L);
		}
		return STEVE_PRE_MIRRORED;
	}

	/**
	 * WoD: reads any skin texture back from OpenGL. Skin mods (SkinPort here) load skins into their own texture
	 * classes, so the reflection on ThreadDownloadImageData / DynamicTexture found nothing and the rower was Steve.
	 */
	private static BufferedImage readGlTexture(ITextureObject texture) {
		int id = texture.getGlTextureId();
		if (id <= 0) return null;
		int previous = org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D);
		org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, id);
		try {
			int w = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_WIDTH);
			int h = org.lwjgl.opengl.GL11.glGetTexLevelParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL11.GL_TEXTURE_HEIGHT);
			if (w <= 0 || h <= 0 || w > 1024 || h > 1024) return null;
			java.nio.IntBuffer buf = org.lwjgl.BufferUtils.createIntBuffer(w * h);
			org.lwjgl.opengl.GL11.glGetTexImage(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, org.lwjgl.opengl.GL12.GL_BGRA, org.lwjgl.opengl.GL12.GL_UNSIGNED_INT_8_8_8_8_REV, buf);
			int[] px = new int[w * h];
			buf.get(px);
			BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			img.setRGB(0, 0, w, h, px, 0, w);
			if (w != TEXTURE_SIZE) { // HD skins: scale to 64 wide
				BufferedImage scaled = new BufferedImage(TEXTURE_SIZE, TEXTURE_SIZE * h / w, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = scaled.createGraphics();
				g.drawImage(img, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
				g.dispose();
				img = scaled;
			}
			return img;
		} finally {
			org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, previous);
		}
	}

	private static BufferedImage getPlayerSkinImage(AbstractClientPlayer player) {
		Minecraft mc = Minecraft.getMinecraft();
		BufferedImage image = null;
		InputStream steveInputStream = null;
		Map<Type, MinecraftProfileTexture> map = mc.func_152342_ad().func_152788_a(player.getGameProfile());
		ITextureObject texture;
		try {
			// WoD: the skin the player model actually uses (skin mods hook getLocationSkin); the profile texture only as before if that is missing
			texture = mc.renderEngine.getTexture(player.getLocationSkin());
			if (texture == null && map.containsKey(Type.SKIN)) {
				texture = mc.renderEngine.getTexture(mc.func_152342_ad().func_152792_a(map.get(Type.SKIN), Type.SKIN));
			}
			if (texture instanceof ThreadDownloadImageData) {
				image = ObfuscationReflectionHelper.getPrivateValue(ThreadDownloadImageData.class, (ThreadDownloadImageData) texture, "field_110560_d", "bufferedImage");
			} else if (texture instanceof DynamicTexture) {
				int width = ObfuscationReflectionHelper.getPrivateValue(DynamicTexture.class, (DynamicTexture) texture, "field_94233_j", "width");
				int height = ObfuscationReflectionHelper.getPrivateValue(DynamicTexture.class, (DynamicTexture) texture, "field_94234_k", "height");
				image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
				image.setRGB(0, 0, width, height, ((DynamicTexture) texture).getTextureData(), 0, width);
			} else if (texture != null) {
				image = readGlTexture(texture); // WoD: skin mods
			}
			if (image == null && texture != null && texture.getGlTextureId() > 0 && !(texture instanceof DynamicTexture)) {
				image = readGlTexture(texture); // WoD: ThreadDownloadImageData that has already uploaded and dropped its image
			}
		} catch (Exception e) {
			e.printStackTrace();
		} finally {
			IOUtils.closeQuietly(steveInputStream);
		}
		return image;
	}

	private static ResourceLocation createResourceLocation(AbstractClientPlayer player) {
		return new ResourceLocation(ModInfo.ID, "skins_madj/" + player.getLocationSkin().hashCode());
	}

	private static void mirrorLimb(int[] pixels, int sx, int sy, int dx, int dy) {
		// top & bottom
		mirrorX(pixels, sx + 4, sy, dx + 4, dy, 8, 4);
		// front & sides
		mirrorY(pixels, sx, sy + 4, dx, dy + 4, 12, 12);
		// back
		mirrorY(pixels, sx + 12, sy + 4, dx + 12, dy + 4, 4, 12);
	}

	private static void mirrorY(int[] pixels, int sx, int sy, int dx, int dy, int width, int height) {
		for (int y = 0; y < height; y++) {
			int si = sx + (sy + y) * TEXTURE_SIZE;
			int di = dx + (dy + y) * TEXTURE_SIZE;
			for (int x = 0, mx = width - 1; x < width; x++, mx--) {
				pixels[di + mx] = pixels[si + x];
			}
		}
	}

	private static void mirrorX(int[] pixels, int sx, int sy, int dx, int dy, int width, int height) {
		for (int y = 0, my = height - 1; y < height; y++, my--) {
			int si = sx + (sy + y) * TEXTURE_SIZE;
			int di = dx + (dy + my) * TEXTURE_SIZE;
			for (int x = 0; x < width; x++) {
				pixels[di + x] = pixels[si + x];
			}
		}
	}
}
