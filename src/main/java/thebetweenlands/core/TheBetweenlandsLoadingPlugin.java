package thebetweenlands.core;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin.MCVersion;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin.TransformerExclusions;

/**
 * WoD: the raw ASM class transformer of BL 1.7.10 is replaced by early mixins (mixins.thebetweenlands.early.json,
 * package thebetweenlands.mixins.early). The class list lives in the json. The OpenGL debug transformer is still
 * available with -Dbl.glDebug=true.
 */
@TransformerExclusions({ "thebetweenlands.core." })
@MCVersion("1.7.10")
public class TheBetweenlandsLoadingPlugin implements IFMLLoadingPlugin, IEarlyMixinLoader {
	/** Set when the early mixins were queued; checked by TheBetweenlandsPreconditions. */
	public static boolean mixinsQueued;

	@Override
	public String[] getASMTransformerClass() {
		if ("true".equals(System.getProperty("bl.glDebug"))) {
			return new String[] { OpenGLDebug.class.getCanonicalName() };
		}
		return null;
	}

	@Override
	public String getModContainerClass() {
		return null;
	}

	@Override
	public String getSetupClass() {
		return null;
	}

	@Override
	public void injectData(Map<String, Object> data) {
	}

	@Override
	public String getAccessTransformerClass() {
		return null;
	}

	@Override
	public String getMixinConfig() {
		return "mixins.thebetweenlands.early.json";
	}

	@Override
	public List<String> getMixins(Set<String> loadedCoreMods) {
		mixinsQueued = true;
		return Collections.emptyList(); // all mixins are listed in the json
	}
}
