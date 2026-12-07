package io.github.whileaway.content;

import io.github.whileaway.core.RailSurveyLogic.Observation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Inspect the existing local signal equipment without changing blocks. */
public final class RailLampObservation {
    public record Reading(Observation site, boolean lit) {}

    private RailLampObservation() {}

    public static Reading inspect(ServerLevel level, BlockPos lamp) {
        if (!level.dimension().equals(Level.OVERWORLD) || !loaded(level, lamp)) return null;
        var state = level.getBlockState(lamp);
        if (!(state.getBlock() instanceof CopperBulbBlock)) return null;
        Reading result = null;
        for (Observation site : new Observation[]{Observation.SIGNAL_OFFICE, Observation.MAINTENANCE_PASSAGE}) {
            int sx = site == Observation.SIGNAL_OFFICE ? -4 : 0;
            int sz = site == Observation.SIGNAL_OFFICE ? 0 : 4;
            int lx = site == Observation.SIGNAL_OFFICE ? -1 : 0;
            int lz = site == Observation.SIGNAL_OFFICE ? 0 : -1;
            for (int turn = 0; turn < 4; turn++) {
                BlockPos sign = lamp.offset(sx, 0, sz);
                BlockPos lever = lamp.offset(lx, 0, lz);
                if (loaded(level, sign) && loaded(level, lever)
                        && level.getBlockState(lever).is(Blocks.LEVER)
                        && RailSurveyKit.readSign(level, sign) == site) {
                    // Reject ambiguous geometry rather than assign the wrong site.
                    if (result != null) return null;
                    result = new Reading(site, state.getValue(BlockStateProperties.LIT));
                }
                int oldX = sx;
                sx = -sz;
                sz = oldX;
                oldX = lx;
                lx = -lz;
                lz = oldX;
            }
        }
        return result;
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }
}
