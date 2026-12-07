package io.github.whileaway;

import io.github.whileaway.core.HallEchoLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.FoldedFigure;
import io.github.whileaway.core.HallPressureLogic;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Natural hall recognition, local presentation and bounded survival pressure. */
public final class HallEchoEvents {
    public record Site(BlockPos center, boolean longZ) {}
    private record Visit(Site site, State state, BlockPos last, HallPressureLogic.State pressure) {}
    private final Map<UUID, Visit> visits = new HashMap<>();
    private final Map<UUID, FoldedFigure> figures = new HashMap<>();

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
                || (box.getYSpan() != 7 && box.getYSpan() != 9)) return null;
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

    public static boolean pressureZone(Site site, BlockPos p) {
        int across=site.longZ()?p.getX()-site.center().getX():p.getZ()-site.center().getZ();
        int along=site.longZ()?p.getZ()-site.center().getZ():p.getX()-site.center().getX();
        return HallPressureLogic.inside(across,along,p.getY()-site.center().getY());
    }

    /** Require the complete, visible perimeter before any extra hazard is possible. */
    public static boolean pressureBoundaryIntact(ServerLevel level, Site site) {
        for(int a=-3;a<=3;a++) for(int l=-2;l<=2;l++) {
            if(Math.abs(a)!=3 && Math.abs(l)!=2) continue;
            var floor=at(site,a,0,l);
            if(!loaded(level,floor) || !level.getBlockState(floor).is(Blocks.YELLOW_CONCRETE)) return false;
        }
        return true;
    }

    /** Damage adapter; the live caller must first enforce all encounter guards. */
    static boolean requestPressureDamage(net.minecraft.world.entity.player.Player p) {
        return p.hurt(p.damageSources().generic(),HallPressureLogic.DAMAGE);
    }

    private static boolean basePressureEligible(ServerPlayer p) {
        return EncounterCoordinator.active(p,Kind.HALL) && p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isSleeping()
                && p.level().dimension().equals(Level.OVERWORLD)
                && StoryConfig.HALL_PRESSURE.get() && StoryConfig.ENCOUNTERS.get()
                && p.serverLevel().getDifficulty()!=Difficulty.PEACEFUL
                && HallPressureLogic.healthEligible(p.getHealth())
                && !p.getAbilities().invulnerable && !p.isInvulnerable();
    }

    private static boolean pressureEligible(ServerPlayer p, Site site) {
        return basePressureEligible(p) && pressureBoundaryIntact(p.serverLevel(),site)
                && p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),
                        m->m.getTarget()==p || m instanceof FoldedFigure).isEmpty();
    }

    /** No automatic biome spawning. Offer a single optional variant during a hall visit. */
    private static FoldedFigure tryFigure(ServerPlayer p,Site site) {
        if(!StoryConfig.HALL_FIGURE.get() || !StoryConfig.ENCOUNTERS.get()
                || p.serverLevel().getDifficulty()==Difficulty.PEACEFUL
                || !HallPressureLogic.healthEligible(p.getHealth())
                || p.getAbilities().invulnerable || p.isInvulnerable()
                || !pressureBoundaryIntact(p.serverLevel(),site)
                || !p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),
                    m->m.getTarget()==p || m instanceof FoldedFigure).isEmpty()
                || p.getRandom().nextInt(3)!=0) return null;
        return spawnFigure(p,site);
    }

    /** Shared placement adapter. Caller owns the encounter selection and eligibility decision. */
    static FoldedFigure spawnFigure(net.minecraft.world.entity.player.Player p,Site site) {
        if(!(p.level() instanceof ServerLevel level))return null;
        for(int along:new int[]{-3,3}) {
            var at=at(site,0,1,along);
            if(!loaded(level,at) || p.blockPosition().distSqr(at)<16
                    || !level.getBlockState(at).isAir()
                    || !level.getBlockState(at.above()).isAir()
                    || !level.getBlockState(at.above(2)).isAir()
                    || !level.getBlockState(at.below()).isCollisionShapeFullBlock(level,at.below())) continue;
            var figure=WhileAway.FOLDED_FIGURE.get().create(level);
            if(figure==null)return null;
            figure.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
            if(!level.noCollision(figure)||!level.isUnobstructed(figure)
                    || !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                         figure.getBoundingBox()).isEmpty()) continue;
            figure.bind(p.getUUID(),site);
            if(level.addFreshEntity(figure))return figure;
        }
        return null;
    }

    private void cancelFigure(UUID owner) {
        var figure=figures.remove(owner);
        if(figure!=null && !figure.isRemoved())figure.endVisit();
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
        var id=event.getEntity().getUUID();
        cancelFigure(id);
        visits.remove(id);
    }

    @SubscribeEvent public void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer p)) return;
        UUID id=p.getUUID(); var pos=p.blockPosition();
        var figure=figures.get(id);
        if(figure!=null){
            var visit=visits.get(id);
            if(figure.isRemoved())figures.remove(id);
            else if(visit==null || visit.state().phase()!=Phase.ACTIVE
                    || visit.site()==null || !p.isAlive() || p.isSleeping() || p.isCreative()
                    || p.isSpectator() || !p.level().dimension().equals(Level.OVERWORLD)
                    || p.level()!=figure.level() || figure.expiredAt(p.serverLevel().getGameTime())
                    || pos.distSqr(visit.last())>64
                    || zone(visit.site(),pos)==Zone.OUTSIDE || zone(visit.site(),pos)==Zone.END_A
                    || zone(visit.site(),pos)==Zone.END_B)cancelFigure(id);
        }
        if(p.tickCount%10!=0) {
            // Check retreat every tick during the grace period, without scanning chunks.
            var visit=visits.get(id);
            if(visit!=null && visit.site()!=null
                    && visit.pressure().phase()==HallPressureLogic.Phase.WARNED) {
                boolean eligible=basePressureEligible(p);
                boolean inside=pressureZone(visit.site(),pos);
                if(!eligible || !inside) {
                    var cancelled=HallPressureLogic.step(visit.pressure(),eligible,inside,
                            p.serverLevel().getGameTime());
                    visits.put(id,new Visit(visit.site(),visit.state(),visit.last(),cancelled.state()));
                    if(cancelled.cue()==HallPressureLogic.Cue.EVADED)
                        p.displayClientMessage(Component.translatable("story.whileaway.hall.pressure.evaded"),true);
                }
            }
            return;
        }
        var old=visits.getOrDefault(id,new Visit(null,HallEchoLogic.initial(),pos,HallPressureLogic.initial()));
        Site site=null;
        if(p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isSleeping()
                && p.level().dimension().equals(Level.OVERWORLD)) {
            site=locate(p.serverLevel(),pos);
            if(site!=null && !EncounterCoordinator.context(p)) site=null;
        }
        var state=old.state();
        var pressure=old.pressure();
        if(site==null || !site.equals(old.site()) || pos.distSqr(old.last())>64) {
            var cancelled=HallEchoLogic.cancel(state);
            if(cancelled.cue()==Cue.STOP && old.site()!=null) send(p,old.site(),false);
            cancelFigure(id);
            state=cancelled.state();
            pressure=HallPressureLogic.initial();
        }
        if(site==null) {
            visits.put(id,new Visit(null,state,pos,pressure)); return;
        }
        if((state.phase()==Phase.WARNED||state.phase()==Phase.ACTIVE)
                &&!EncounterCoordinator.active(p,Kind.HALL)){
            var cancelled=HallEchoLogic.cancel(state);
            if(cancelled.cue()==Cue.STOP)send(p,site,false);
            cancelFigure(id);
            visits.put(id,new Visit(site,cancelled.state(),pos,HallPressureLogic.initial()));return;
        }
        var result=HallEchoLogic.step(state,zone(site,pos),p.serverLevel().getGameTime());
        if(result.cue()==Cue.WARNING&&!EncounterCoordinator.reserve(p,Kind.HALL)){
            visits.put(id,new Visit(site,HallEchoLogic.cancel(state).state(),pos,HallPressureLogic.initial()));return;
        }
        if(result.cue()==Cue.START) {
            pressure=HallPressureLogic.initial();
            cancelFigure(id);
            var spawned=tryFigure(p,site);
            if(spawned!=null){
                figures.put(id,spawned);
                pressure=HallPressureLogic.step(pressure,false,false,p.serverLevel().getGameTime()).state();
            }
        }
        if(result.state().phase()!=Phase.ACTIVE){
            cancelFigure(id);
            pressure=HallPressureLogic.initial();
        }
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
        if(result.state().phase()==Phase.ACTIVE) {
            var hazard=HallPressureLogic.step(pressure,pressureEligible(p,site),
                    pressureZone(site,pos),p.serverLevel().getGameTime());
            pressure=hazard.state();
            // Consume the pulse before any damage callback can reenter game code.
            visits.put(id,new Visit(site,result.state(),pos,pressure));
            switch(hazard.cue()) {
                case WARNING -> {
                    StoryEvents.sound(p,WhileAway.KNOCK.get(),SoundSource.BLOCKS,site.center().above(5),.6f);
                    var warning=Component.translatable("story.whileaway.hall.pressure.warning");
                    p.displayClientMessage(warning,false);
                    p.displayClientMessage(warning,true);
                }
                case STRIKE -> {
                    // Keep normal vanilla damage hooks, immunity and armor behavior.
                    if(pressureEligible(p,site) && pressureZone(site,p.blockPosition())) {
                        boolean hit=requestPressureDamage(p);
                        StoryEvents.sound(p,SoundEvents.ANVIL_LAND,SoundSource.BLOCKS,site.center().above(5),.45f);
                        p.displayClientMessage(Component.translatable(hit
                                ? "story.whileaway.hall.pressure.hit"
                                : "story.whileaway.hall.pressure.resolved"),true);
                    }
                }
                case EVADED -> p.displayClientMessage(Component.translatable("story.whileaway.hall.pressure.evaded"),true);
                case NONE -> {}
            }
        } else {
            visits.put(id,new Visit(site,result.state(),pos,pressure));
        }
    }
}
