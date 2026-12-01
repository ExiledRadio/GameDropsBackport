package com.exiledradio.gamedropsbackport.selftest;

import com.exiledradio.gamedropsbackport.GameDropsBackport;

/**
 * {@code biomes.weights} on a "one cell in N" rule: weight 1 is the old rule exactly, 0 none, 0.5 a subset of about
 * half, 2 a superset of about twice; and the census, the share of 16-block grid columns over +-8192 at 0, 1 and 3.
 */
public final class WeightChecks {

    /** The old rule, before weights: does the cell hold a patch. */
    public interface Old {
        boolean has(int cellX, int cellZ);
    }

    /** The patch of a cell under a weight, or null. */
    public interface Cell {
        int[] patch(int cellX, int cellZ, double weight);
    }

    /** Whether a column is in the biome under a weight; {@code surface}: with the column biome conditions too. */
    public interface Column {
        boolean in(int x, int z, double weight, boolean surface);
    }

    private WeightChecks() {
    }

    /** The census seed's (12345) default world biomes, made as a world's are (so with the dappled forest's layer). */
    public static net.minecraft.world.biome.BiomeProvider censusBiomes() {
        return new net.minecraft.world.biome.BiomeProvider(new net.minecraft.world.storage.WorldInfo(new net.minecraft.world.WorldSettings(
                CENSUS_SEED, net.minecraft.world.GameType.SURVIVAL, true, false, net.minecraft.world.WorldType.DEFAULT), "census"));
    }

    public static final long CENSUS_SEED = 12345L;

    public static void cells(Check check, String name, Old old, Cell rule) {
        int same = 0, cells = 0, def = 0, half = 0, twice = 0, none = 0, notSuperset = 0, notSubset = 0, moved = 0;
        for (int cx = -150; cx < 150; cx++) {
            for (int cz = -150; cz < 150; cz++) {
                cells++;
                boolean o = old.has(cx, cz);
                int[] p1 = rule.patch(cx, cz, 1.0D), p0 = rule.patch(cx, cz, 0.0D);
                int[] ph = rule.patch(cx, cz, 0.5D), p2 = rule.patch(cx, cz, 2.0D);
                if ((p1 != null) == o) {
                    same++;
                }
                if (p1 != null) {
                    def++;
                }
                if (p0 != null) {
                    none++;
                }
                if (ph != null) {
                    half++;
                    if (p1 == null) {
                        notSubset++;
                    }
                }
                if (p2 != null) {
                    twice++;
                }
                if (p1 != null && (p2 == null || !java.util.Arrays.equals(p1, p2))) {
                    notSuperset++;
                }
                if (p1 != null && ph != null && !java.util.Arrays.equals(p1, ph)) {
                    moved++;
                }
            }
        }
        GameDropsBackport.LOGGER.info("SELFTEST {} weights over {} cells: w1 {} w0 {} w0.5 {} w2 {}", name, cells, def, none, half, twice);
        check.eq(cells, same, name + " weight 1: the old rule on every cell");
        check.eq(0, none, name + " weight 0: no cell");
        check.eq(0, notSubset, name + " weight 0.5: only default cells");
        check.eq(0, moved, name + " weight 0.5: the kept patches unchanged");
        check.ok(half > def * 0.45 && half < def * 0.55, name + " weight 0.5: about half (" + half + " of " + def + ")");
        check.eq(0, notSuperset, name + " weight 2: every default patch, unchanged");
        check.ok(twice > def * 1.9 && twice < def * 2.1, name + " weight 2: about twice (" + twice + " of " + def + ")");
    }

    /** The census: the share of columns on a 16-block grid over +-8192, at weights 1, 0 and 3. */
    public static void census(Check check, String name, Column column) {
        double[] weights = {1.0D, 0.0D, 3.0D};
        double[] shapes = new double[3], surfaces = new double[3];
        int n = 0;
        for (int x = -8192; x < 8192; x += 16) {
            for (int z = -8192; z < 8192; z += 16) {
                n++;
                for (int i = 0; i < 3; i++) {
                    if (column.in(x, z, weights[i], false)) {
                        shapes[i]++;
                        if (column.in(x, z, weights[i], true)) {
                            surfaces[i]++;
                        }
                    }
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            GameDropsBackport.LOGGER.info("SELFTEST CENSUS {} weight {}: {}% of columns in a patch, {}% with its biome conditions ({} columns)",
                    name, weights[i], String.format(java.util.Locale.ROOT, "%.3f", 100.0 * shapes[i] / n),
                    String.format(java.util.Locale.ROOT, "%.3f", 100.0 * surfaces[i] / n), n);
        }
        check.eq(0.0D, shapes[1], name + " census weight 0: no column");
        check.ok(shapes[2] > shapes[0] * 1.8, name + " census weight 3: well above the default (" + shapes[2] + " vs " + shapes[0] + ")");
    }
}
