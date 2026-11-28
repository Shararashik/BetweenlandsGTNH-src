package thebetweenlands.client.render.block;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;

/**
 * WoD: the plant and swamp water renderers marked for Angelica: it builds these blocks in its chunk builder threads, one
 * renderer instance per thread, instead of running them one by one on the main thread and copying the result (spark
 * 2026-11-28: 14% of the client main thread). Shared state they had: the lazily made plant models (now made once,
 * synchronized) and the rotation matrix of ModelConverter (now one per thread). Without Angelica the annotation is
 * ignored. Off: Betweenlands config, Rendering, "Thread safe plant and water rendering".
 */
public final class ThreadSafeBlockRenderers {
	private ThreadSafeBlockRenderers() {}

	@ThreadSafeISBRH(perThread = true)
	public static class Plant extends BlockModelPlantRenderer {
		public Plant() {}
	}

	@ThreadSafeISBRH(perThread = true)
	public static class SwampWater extends BlockSwampWaterRenderer {
		public SwampWater() {}
	}
}
