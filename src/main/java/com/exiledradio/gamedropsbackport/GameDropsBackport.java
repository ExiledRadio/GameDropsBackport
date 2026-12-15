package com.exiledradio.gamedropsbackport;

import com.exiledradio.backportcore.worldgen.BiomeWeights;
import com.exiledradio.backportcore.settings.BackportSettings;
import com.exiledradio.gamedropsbackport.camps.CampsContent;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Game Drops Backport: Minecraft's 26.x game drops (26.1 Tiny Takeover, 26.2, 26.3 and later 26.x) for 1.12.2.
 *
 * <h2>Layout</h2>
 * One package per stream of content (see {@code docs/PLAN.md}): each registers its own blocks, items,
 * entities and sounds from its own {@code @Mod.EventBusSubscriber} class, behind its own config
 * category's {@code enabled} switch. This class only calls each stream's lifecycle hooks, one line per stream.
 *
 * <h2>Behavior source</h2>
 * Current Java Edition as minecraft.wiki describes it; each 26.x release's client jar for assets and names.
 */
@Mod(
        modid = GameDropsBackport.MOD_ID,
        name = GameDropsBackport.MOD_NAME,
        version = GameDropsBackport.VERSION,
        acceptedMinecraftVersions = "[1.12.2]",
        // Newer releases, read by Forge's update check and Backport Core's settings screen.
        updateJSON = "https://raw.githubusercontent.com/ExiledRadio/BackportCore/main/updates/gamedropsbackport.json",
        dependencies = "required-after:backportcore@[1.9.0,)"
)
public final class GameDropsBackport {

    public static final String MOD_ID = "gamedropsbackport";
    /** From gradle.properties' mod_name, the one place the display name is written. */
    public static final String MOD_NAME = "@MOD_NAME@";
    public static final String VERSION = "@VERSION@";

    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    /**
     * How often each of this mod's biomes generates: its lines in Backport Core's one {@code biomes.weights} list
     * (Core 1.6.0), set on Core's Biome Weights page. Core read this mod's own list, from before, across once.
     */
    public static final BiomeWeights BIOME_WEIGHTS = BiomeWeights.of(MOD_ID)
            .register("dappled_forest", 1.0D, "gamedropsbackport:red_shrub|minecraft:tallgrass@1")
            .register("sulfur_caves", 1.0D, "gamedropsbackport:red_shrub|minecraft:tallgrass@1")
            .register("ice_caves", 1.0D, "gamedropsbackport:red_shrub|minecraft:tallgrass@1");

    @Mod.Instance(MOD_ID)
    public static GameDropsBackport instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // Core's settings screen lists the family members it knows by itself; this mod is newer than Core 1.4.0's
        // list, so it registers its page.
        BackportSettings.register(MOD_ID, ModConfig.class);
        com.exiledradio.gamedropsbackport.frostbite.VanillaIds.registerFixes();
        com.exiledradio.gamedropsbackport.network.NetworkHandler.init();
        com.exiledradio.gamedropsbackport.changes.VanillaSounds.init();
        com.exiledradio.gamedropsbackport.sulfur.SulfurContent.preInit();
        com.exiledradio.gamedropsbackport.poplar.PoplarContent.preInit(event.getSide().isClient());
        // Boats are Backport Core's (boat/); ours saved before load as Core's.
        com.exiledradio.gamedropsbackport.poplar.boat.BoatContent.preInit();
        CampsContent.preInit();
        com.exiledradio.gamedropsbackport.sulfurcaves.SulfurCavesContent.preInit();
        com.exiledradio.gamedropsbackport.lookfeel.LookAndFeel.preInit(event.getSide().isClient());
        com.exiledradio.gamedropsbackport.babies.BabiesContent.preInit();
        com.exiledradio.gamedropsbackport.iceblocks.IceBlocksContent.preInit();
        com.exiledradio.gamedropsbackport.icecaves.IceCavesContent.preInit();
        com.exiledradio.gamedropsbackport.frostbite.FrostbiteContent.preInit();
        com.exiledradio.gamedropsbackport.jukebox.JukeboxContent.preInit();
        com.exiledradio.gamedropsbackport.changes.DeepFreezeChanges.preInit();
        if (event.getSide().isClient()) {
            try {
                Class.forName("com.exiledradio.gamedropsbackport.changes.client.IceAmbience").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Ice ambience failed to start", e);
            }
        }
        if (event.getSide().isClient() && com.exiledradio.gamedropsbackport.frostbite.FrostbiteContent.enabled()) {
            try {
                Class.forName("com.exiledradio.gamedropsbackport.frostbite.client.FrostbiteClient").getMethod("preInit").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Frostbite renderers failed to register", e);
            }
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        com.exiledradio.gamedropsbackport.softblocks.SoftBlocks.init();
        com.exiledradio.gamedropsbackport.babies.BabiesContent.init();
        com.exiledradio.gamedropsbackport.poplar.PoplarContent.init();
        CampsContent.init();
        com.exiledradio.gamedropsbackport.sulfurcaves.SulfurCavesContent.init();
        com.exiledradio.gamedropsbackport.icecaves.IceCavesContent.init();
        com.exiledradio.gamedropsbackport.frostbite.FrostbiteContent.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (event.getSide().isClient()) {
            // Reached by name, so the dedicated server never loads a client class.
            try {
                Class.forName("com.exiledradio.gamedropsbackport.babies.client.BabyRenderers").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.error("Baby renderers failed to install", e);
            }
        }
        com.exiledradio.gamedropsbackport.sulfurcube.SulfurCubes.postInit();
        com.exiledradio.gamedropsbackport.sulfurcaves.SulfurCavesContent.postInit();
        com.exiledradio.gamedropsbackport.changes.Changes.postInit();
        com.exiledradio.gamedropsbackport.frostbite.FrostbiteContent.postInit();
        com.exiledradio.gamedropsbackport.icecaves.IceCavesContent.postInit();
        com.exiledradio.gamedropsbackport.changes.DeepFreezeChanges.postInit();
        CampsContent.postInit();
    }

    @Mod.EventHandler
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerStartingEvent event) {
        com.exiledradio.gamedropsbackport.changes.Changes.serverStarting(event);
    }

    /**
     * Runs the release-jar patch check when asked ({@code tools/release/boot-server.sh}), then starts the headless
     * self-test when a test build asks for one ({@code -Pselftest=<stream>}).
     *
     * <p>The self-test is reached by name, so a release jar - which has no test classes - never links against it.
     */
    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        PatchCheck.runIfAsked();
        String selftest = System.getProperty(MOD_ID + ".selftest");
        if (selftest == null || selftest.isEmpty()) {
            return;
        }
        try {
            Class.forName("com.exiledradio.gamedropsbackport.selftest.SelfTestRunner")
                    .getMethod("start", String.class).invoke(null, selftest);
        } catch (ReflectiveOperationException e) {
            LOGGER.error("SELFTEST DONE pass=0 fail=1: '{}' requested but the test classes are not in this build.", selftest, e);
            // A test run must always end, or it holds its port and its log files.
            net.minecraftforge.fml.common.FMLCommonHandler.instance().getMinecraftServerInstance().initiateShutdown();
        }
    }
}
