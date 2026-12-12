package com.exiledradio.gamedropsbackport.asm;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import com.exiledradio.backportcore.asm.AsmUtil;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * This mod's own small coremod: the bytecode patches 26.x's behavior needs where 1.12.2 has no hook. One transformer
 * per patch, each documented in {@code docs/PATCHES.md}. No MixinBooter.
 *
 * <p>Named in the jar's manifest ({@code FMLCorePlugin}, with {@code FMLCorePluginContainsFMLMod}) and, in the dev
 * environment, by {@code -Dfml.coreMods.load}. A transformer only rewrites a call or adds a call to a hook in the
 * mod's own packages; the hook keeps 1.12.2's behavior while its stream is off.
 *
 * <p>The patches: the changes stream's P1-P5 ({@link ChangesTransformer}); the camps' P6 ({@link LootOriginTransformer}); the changes stream's P7 (spam counters); 26.4's P8-P11 ({@link DeepFreezeTransformer}); the babies' P12 ({@link SoundVariantsTransformer}).
 */
@IFMLLoadingPlugin.Name("Game Drops Backport Core")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.exiledradio.gamedropsbackport.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class GameDropsCore implements IFMLLoadingPlugin {

    public static final Logger LOG = LogManager.getLogger("Game Drops Backport Core");

    /** Every transformer, in the order they run. */
    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (GameDropsCore.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            LOG.error("Backport Core 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return new String[]{"com.exiledradio.gamedropsbackport.asm.ChangesTransformer",
                "com.exiledradio.gamedropsbackport.asm.LootOriginTransformer", "com.exiledradio.gamedropsbackport.asm.DeepFreezeTransformer",
                "com.exiledradio.gamedropsbackport.asm.SoundVariantsTransformer"};
    }

    /** The classes the transformers patch on both sides, for {@code PatchCheck}: each transformer's TARGETS. */
    public static String[] serverTargets() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        java.util.Collections.addAll(out, ChangesTransformer.TARGETS);
        java.util.Collections.addAll(out, LootOriginTransformer.TARGETS);
        java.util.Collections.addAll(out, DeepFreezeTransformer.TARGETS);
        java.util.Collections.addAll(out, SoundVariantsTransformer.TARGETS);
        return out.toArray(new String[0]);
    }

    /** The classes patched only on the client, for {@code PatchCheck}. */
    public static String[] clientTargets() {
        return new String[0];
    }

    @Nullable
    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Nullable
    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
