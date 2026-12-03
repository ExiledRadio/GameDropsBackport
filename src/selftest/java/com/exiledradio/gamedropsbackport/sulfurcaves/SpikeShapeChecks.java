package com.exiledradio.gamedropsbackport.sulfurcaves;

import com.exiledradio.backportcore.speleothem.BlockSpeleothem;
import com.exiledradio.gamedropsbackport.sulfur.BlockSulfurSpike;
import com.exiledradio.gamedropsbackport.sulfur.Thickness;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Scans a region's pointed blocks (sulfur spikes, and Core's speleothems such as icicles) for shapes that are never
 * valid: a tip with the same block pointing the same way right in front of it (tips stacked on tips), and any segment
 * whose thickness is not what its neighbors give it (26.3's calculateDripstoneThickness).
 */
public final class SpikeShapeChecks {

    public int spikes, stackedTips, badThickness;
    String firstBad = "";

    public static SpikeShapeChecks scan(World w, int x0, int z0, int x1, int z1, int y0, int y1) {
        SpikeShapeChecks r = new SpikeShapeChecks();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x1; x++) {
            for (int z = z0; z < z1; z++) {
                for (int y = y0; y < y1; y++) {
                    BlockPos p = m.setPos(x, y, z);
                    IBlockState s = w.getBlockState(p);
                    if (s.getBlock() instanceof BlockSulfurSpike) {
                        EnumFacing d = s.getValue(BlockSulfurSpike.VERTICAL_DIRECTION);
                        Thickness t = s.getValue(BlockSulfurSpike.THICKNESS);
                        r.record(p, t != BlockSulfurSpike.calculateThickness(w, p, d, t == Thickness.TIP_MERGE), t + " " + d + " ahead "
                                + w.getBlockState(p.offset(d)) + " behind " + w.getBlockState(p.offset(d.getOpposite())));
                        r.stackedBehind(w, p, s, d, t);
                    } else if (s.getBlock() instanceof BlockSpeleothem) {
                        BlockSpeleothem b = (BlockSpeleothem) s.getBlock();
                        EnumFacing d = s.getValue(BlockSpeleothem.VERTICAL_DIRECTION);
                        com.exiledradio.backportcore.speleothem.Thickness t = s.getValue(BlockSpeleothem.THICKNESS);
                        r.spikes++;
                        IBlockState behind = w.getBlockState(p.offset(d.getOpposite()));
                        if (t == com.exiledradio.backportcore.speleothem.Thickness.TIP && behind.getBlock() == s.getBlock()
                                && behind.getValue(BlockSpeleothem.VERTICAL_DIRECTION) == d
                                && behind.getValue(BlockSpeleothem.THICKNESS) == com.exiledradio.backportcore.speleothem.Thickness.TIP) {
                            r.stackedTips++;
                            r.note(p, "icicle tips stacked");
                        }
                        if (t != b.calculateThickness(w, p, d, t == com.exiledradio.backportcore.speleothem.Thickness.TIP_MERGE)) {
                            r.badThickness++;
                            r.note(p, "icicle thickness " + t);
                        }
                    }
                }
            }
        }
        return r;
    }

    private void record(BlockPos p, boolean bad, String t) {
        spikes++;
        if (bad) {
            badThickness++;
            note(p, "thickness " + t);
        }
    }

    /** A tip whose block behind (away from the tip direction) is the same spike pointing the same way as a tip. */
    private void stackedBehind(World w, BlockPos p, IBlockState s, EnumFacing d, Thickness t) {
        IBlockState behind = w.getBlockState(p.offset(d.getOpposite()));
        if (t == Thickness.TIP && behind.getBlock() == s.getBlock() && behind.getValue(BlockSulfurSpike.VERTICAL_DIRECTION) == d
                && behind.getValue(BlockSulfurSpike.THICKNESS) == Thickness.TIP) {
            stackedTips++;
            note(p, "tips stacked");
        }
    }

    final java.util.List<String> all = new java.util.ArrayList<String>();

    private void note(BlockPos p, String what) {
        if (all.size() < 8) {
            all.add(what + " at " + p);
        }
        if (firstBad.isEmpty()) {
            firstBad = what + " at " + p;
        }
    }

    @Override
    public String toString() {
        return spikes + " pointed blocks, " + stackedTips + " stacked tips, " + badThickness + " wrong thickness"
                + (firstBad.isEmpty() ? "" : " (first: " + firstBad + ")");
    }
}
