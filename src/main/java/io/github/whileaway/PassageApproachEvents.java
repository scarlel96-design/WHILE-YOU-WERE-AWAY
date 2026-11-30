package io.github.whileaway;

import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.core.PassageApproachLogic;
import io.github.whileaway.core.PassageApproachLogic.*;
import io.github.whileaway.core.RailSurveyLogic.Observation;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Player-local atmosphere in an existing, intact natural passage. */
public final class PassageApproachEvents {
    public record Site(BlockPos entrance, BlockPos sign) {}
    private record Visit(Site site, State state, BlockPos last) {}
    private final Map<UUID, Visit> visits = new HashMap<>();

    /** Find original staircase and sign positions in any of the four rotations. */
    public static Site inspect(ServerLevel level, BoundingBox box) {
        int[][] offsets = {{8,1,10,12,17,21},{19,8,8,10,21,17},
                {8,19,6,8,17,21},{1,8,12,6,21,17}};
        Site found = null;
        for (int[] o : offsets) {
            if (box.getXSpan() != o[4] || box.getZSpan() != o[5]) continue;
            var stair = new BlockPos(box.minX()+o[0], box.minY()+3, box.minZ()+o[1]);
            var sign = new BlockPos(box.minX()+o[2], box.minY()+1, box.minZ()+o[3]);
            if (!loaded(level, stair) || !loaded(level, sign)) continue;
            if (!level.getBlockState(stair).is(Blocks.STONE_BRICK_STAIRS)
                    || RailSurveyKit.readSign(level, sign) != Observation.MAINTENANCE_PASSAGE) continue;
            if (found != null) return null;
            found = new Site(stair.above(), sign);
        }
        return found;
    }

    private static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    private record Location(Site site, Zone zone) {}

    private static Location locate(ServerLevel level, BlockPos pos) {
        var target = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(WhileAway.id("rail_maintenance_passage"));
        if (target == null) return null;
        Location found = null;
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                var chunk = level.getChunkSource().getChunkNow(cx+dx, cz+dz);
                if (chunk == null) continue;
                var start = chunk.getStartForStructure(target);
                if (start == null || !start.isValid() || start.getPieces().size() != 1) continue;
                var box = start.getPieces().getFirst().getBoundingBox();
                if (!box.isInside(pos)) continue;
                var site = inspect(level, box);
                if (site == null) continue;
                Zone zone = pos.distSqr(site.entrance()) <= 9 ? Zone.ENTRY
                        : pos.distSqr(site.sign()) <= 9 ? Zone.SIGN : Zone.INSIDE;
                if (found != null) return null;
                found = new Location(site, zone);
            }
        }
        return found;
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        visits.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0) return;
        UUID id = p.getUUID();
        var pos = p.blockPosition();
        var old = visits.getOrDefault(id, new Visit(null, PassageApproachLogic.initial(), pos));
        if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.isSleeping()
                || !p.level().dimension().equals(Level.OVERWORLD)
                || !StoryStorage.available(p.getServer()) || SceneRecovery.busy(p)) {
            visits.put(id, new Visit(null, PassageApproachLogic.cancel(old.state()), pos));
            return;
        }
        var location = locate(p.serverLevel(), pos);
        if (location == null) {
            visits.put(id, new Visit(null, PassageApproachLogic.cancel(old.state()), pos));
            return;
        }
        var state = old.state();
        if (!location.site().equals(old.site()) || pos.distSqr(old.last()) > 64) {
            state = PassageApproachLogic.cancel(state);
        }
        var next = PassageApproachLogic.step(state, location.zone(), p.serverLevel().getGameTime());
        visits.put(id, new Visit(location.site(), next.state(), pos));
        if (next.cue() == Cue.STEPS) {
            StoryEvents.sound(p, WhileAway.STEPS.get(), SoundSource.BLOCKS,
                    location.site().entrance(), 0.55f);
            p.displayClientMessage(Component.translatable("story.whileaway.passage.approach.steps"), true);
        } else if (next.cue() == Cue.RETURNED) {
            p.displayClientMessage(Component.translatable("story.whileaway.passage.approach.returned"), true);
        }
    }
}
