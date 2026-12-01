package com.exiledradio.gamedropsbackport.poplar;

import com.exiledradio.gamedropsbackport.GameDropsBackport;
import com.exiledradio.gamedropsbackport.selftest.Check;

import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.IntCache;

/**
 * For the poplar self-test: {@code biomes.weights}' dappled_forest on {@link DappledForestLayer.Dappled}, over a field of
 * cool plains (every cell a candidate): weight 1 is the old one draw exactly, 0 none, 0.5 a subset of about half, 2 a
 * superset of about twice.
 */
public final class DappledWeightChecks {

    private static final int DAPPLED = 9999, SIDE = 256;

    private DappledWeightChecks() {
    }

    public static void run(Check check, long seed) {
        GenLayer plains = fill(Biome.getIdForBiome(Biomes.PLAINS)), cool = fill(DappledForestLayer.COOL);
        // The rule before weights, as it was: one cool plains cell in CHANCE, by the layer's own seed.
        GenLayer old = new GenLayer(26300L) {
            @Override
            public int[] getInts(int x, int z, int width, int depth) {
                int[] out = IntCache.getIntCache(width * depth);
                for (int dz = 0; dz < depth; dz++) {
                    for (int dx = 0; dx < width; dx++) {
                        initChunkSeed(x + dx, z + dz);
                        out[dx + dz * width] = nextInt(DappledForestLayer.CHANCE) == 0 ? DAPPLED : 0;
                    }
                }
                return out;
            }
        };
        old.initWorldGenSeed(seed);
        int same = 0, cells = 0, def = 0, none = 0, half = 0, twice = 0, notSubset = 0, notSuperset = 0;
        for (int bx = -2; bx < 2; bx++) {
            for (int bz = -2; bz < 2; bz++) {
                int x = bx * SIDE, z = bz * SIDE;
                int[] o = old.getInts(x, z, SIDE, SIDE).clone();
                int[] w1 = layer(plains, cool, seed, 1.0D).getInts(x, z, SIDE, SIDE).clone();
                int[] w0 = layer(plains, cool, seed, 0.0D).getInts(x, z, SIDE, SIDE).clone();
                int[] wh = layer(plains, cool, seed, 0.5D).getInts(x, z, SIDE, SIDE).clone();
                int[] w2 = layer(plains, cool, seed, 2.0D).getInts(x, z, SIDE, SIDE).clone();
                for (int i = 0; i < o.length; i++) {
                    cells++;
                    boolean d1 = w1[i] == DAPPLED;
                    if (d1 == (o[i] == DAPPLED)) {
                        same++;
                    }
                    def += d1 ? 1 : 0;
                    none += w0[i] == DAPPLED ? 1 : 0;
                    if (wh[i] == DAPPLED) {
                        half++;
                        notSubset += d1 ? 0 : 1;
                    }
                    twice += w2[i] == DAPPLED ? 1 : 0;
                    notSuperset += d1 && w2[i] != DAPPLED ? 1 : 0;
                }
            }
        }
        GameDropsBackport.LOGGER.info("SELFTEST dappled forest weights over {} cool plains cells: w1 {} w0 {} w0.5 {} w2 {}",
                cells, def, none, half, twice);
        check.eq(cells, same, "dappled forest weight 1: the old rule on every cell");
        check.ok(def > cells / 3 * 0.95 && def < cells / 3 * 1.05, "dappled forest weight 1: one in 3 (" + def + " of " + cells + ")");
        check.eq(0, none, "dappled forest weight 0: no cell");
        check.eq(0, notSubset, "dappled forest weight 0.5: only default cells");
        check.ok(half > def * 0.45 && half < def * 0.55, "dappled forest weight 0.5: about half (" + half + " of " + def + ")");
        check.eq(0, notSuperset, "dappled forest weight 2: every default cell");
        check.ok(twice > def * 1.9 && twice < def * 2.1, "dappled forest weight 2: about twice (" + twice + " of " + def + ")");
    }

    private static GenLayer layer(GenLayer plains, GenLayer cool, long seed, double weight) {
        GenLayer l = new DappledForestLayer.Dappled(plains, cool, DAPPLED, weight);
        l.initWorldGenSeed(seed);
        return l;
    }

    private static GenLayer fill(int value) {
        return new GenLayer(0L) {
            @Override
            public int[] getInts(int x, int z, int width, int depth) {
                int[] out = IntCache.getIntCache(width * depth);
                java.util.Arrays.fill(out, value);
                return out;
            }
        };
    }
}
