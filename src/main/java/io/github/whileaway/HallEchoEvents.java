package io.github.whileaway;

import io.github.whileaway.core.HallEchoLogic;
import io.github.whileaway.core.HallEchoLogic.*;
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
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Read-only natural hall recognition and player-local presentation. */
public final class HallEchoEvents {
    public record Site(BlockPos center, boolean longZ) {}
    private record Visit(Site site, State state, BlockPos last) {}
    private final Map<UUID, Visit> visits = new HashMap<>();

    private static boolean loaded(ServerLevel level, BlockPos p) {
        return level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null;
    }

    private static BlockPos at(Site site, int across, int y, int along) {
        return site.longZ() ? site.center().offset(across,y,along)
                : site.center().offset(along,y,across);
    }

    public static Site inspect(ServerLevel level, BoundingBox box) {
        boolean longZ = box.getXSpan() == 15 && box.getZSpan() == 19;
        if ((!longZ && (box.getXSpan() != 19 || box.getZSpan() != 15))
                || box.getYSpan() != 7) return null;
        var site = new Site(new BlockPos((box.minX()+box.maxX())/2,box.minY(),
                (box.minZ()+box.maxZ())/2),longZ);
        // Require the actual central hazard, both exits and a pair of original room signs.
        for (int a=-2;a<=2;a++) for (int l=-1;l<=1;l++) {
            var p=at(site,a,0,l);
            if (!loaded(level,p) || !level.getBlockState(p).is(Blocks.MAGMA_BLOCK)) return null;
        }
        for (int l : new int[]{-9,9}) for (int a=-1;a<=1;a++) for (int y=1;y<=2;y++) {
            var p=at(site,a,y,l);
            if (!loaded(level,p) || !level.getBlockState(p).isAir()) return null;
        }
        int signs=0;
        for (int a : new int[]{-2,2}) for (int l : new int[]{-5,-3,3,5}) {
            var p=at(site,a,2,l);
            if (!loaded(level,p)) return null;
            if (level.getBlockEntity(p) instanceof SignBlockEntity s
                    && s.getFrontText().getMessage(0,false).getString().equals("02")
                    && s.getFrontText().getMessage(2,false).getString().equals("WAITING ROOM")) signs++;
        }
        if (signs<2) return null;
        // Keep the visual path clear of player-built ceiling fixtures.
        for (int a=-1;a<=1;a++) for (int y=4;y<=5;y++) {
            var p=at(site,a,y,0);
            if (!loaded(level,p) || !level.getBlockState(p).isAir()) return null;
        }
        // A modified bypass must not be treated as an intact hall.
        for (int a : new int[]{-5,-4,4,5}) for (int l=-8;l<=8;l++) {
            var floor=at(site,a,0,l);
            if (!loaded(level,floor) || !level.getBlockState(floor).is(Blocks.POLISHED_ANDESITE)
                    || !level.getBlockState(floor.above()).isAir()
                    || !level.getBlockState(floor.above(2)).isAir()) return null;
        }
        return site;
    }

    public static Zone zone(Site site, BlockPos p) {
        int across=site.longZ()?p.getX()-site.center().getX():p.getZ()-site.center().getZ();
        int along=site.longZ()?p.getZ()-site.center().getZ():p.getX()-site.center().getX();
        int y=p.getY()-site.center().getY();
        if (Math.abs(across)>6 || Math.abs(along)>9 || y<1 || y>3) return Zone.OUTSIDE;
        if (along<=-7) return Zone.END_A;
        if (along>=7) return Zone.END_B;
        if (Math.abs(along)<=3) return Zone.APPROACH;
        return Zone.ROOM;
    }

    private static Site locate(ServerLevel level, BlockPos pos) {
        var target=level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(WhileAway.id("repeated_waiting_hall"));
        if (target==null) return null;
        Site found=null;
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            var chunk=level.getChunkSource().getChunkNow((pos.getX()>>4)+x,(pos.getZ()>>4)+z);
            if(chunk==null) continue;
            var start=chunk.getStartForStructure(target);
            if(start==null || !start.isValid() || start.getPieces().size()!=1) continue;
            var box=start.getPieces().getFirst().getBoundingBox();
            if(!box.isInside(pos)) continue;
            var site=inspect(level,box);
            if(site==null) continue;
            if(found!=null) return null;
            found=site;
        }
        return found;
    }

    private static void send(ServerPlayer p, Site site, boolean active) {
        PacketDistributor.sendToPlayer(p,new HallEchoPayload(site.center(),site.longZ(),active));
    }

    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        visits.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent public void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer p) || p.tickCount%10!=0) return;
        UUID id=p.getUUID(); var pos=p.blockPosition();
        var old=visits.getOrDefault(id,new Visit(null,HallEchoLogic.initial(),pos));
        Site site=null;
        if(p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isSleeping()
                && p.level().dimension().equals(Level.OVERWORLD)) {
            site=locate(p.serverLevel(),pos);
            if(site!=null && (!StoryStorage.available(p.getServer()) || SceneRecovery.busy(p))) site=null;
        }
        var state=old.state();
        if(site==null || !site.equals(old.site()) || pos.distSqr(old.last())>64) {
            var cancelled=HallEchoLogic.cancel(state);
            if(cancelled.cue()==Cue.STOP && old.site()!=null) send(p,old.site(),false);
            state=cancelled.state();
        }
        if(site==null) {
            visits.put(id,new Visit(null,state,pos)); return;
        }
        var result=HallEchoLogic.step(state,zone(site,pos),p.serverLevel().getGameTime());
        visits.put(id,new Visit(site,result.state(),pos));
        switch(result.cue()) {
            case WARNING -> {
                StoryEvents.sound(p,WhileAway.KNOCK.get(),SoundSource.BLOCKS,site.center().above(5),.35f);
                p.displayClientMessage(Component.translatable("story.whileaway.hall.warning"),true);
            }
            case START -> {
                send(p,site,true);
                p.displayClientMessage(Component.translatable("story.whileaway.hall.anomaly"),true);
            }
            case STOP -> {
                send(p,site,false);
                p.displayClientMessage(Component.translatable("story.whileaway.hall.recovery"),true);
            }
            case NONE -> {}
        }
    }
}
