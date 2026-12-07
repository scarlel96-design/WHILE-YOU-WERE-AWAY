package io.github.whileaway;

import io.github.whileaway.content.DeepEchoSpace;
import io.github.whileaway.core.DeepEchoLogic;
import io.github.whileaway.core.DeepEchoLogic.Rhythm;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional cave anomaly. Only confirmed rock removals contribute to the rhythm. */
public final class DeepEchoEvents {
    private record Pending(BlockPos pos,BlockState before,long at){}
    private record Sample(BlockPos anchor,Rhythm rhythm){}
    private record Visit(BlockPos anchor,BlockPos origin,int turns,Rhythm rhythm,long start,long last,int cue){}
    private final Map<ServerPlayer,Pending> pending=new WeakHashMap<>();
    private final Map<ServerPlayer,Sample> samples=new WeakHashMap<>();
    private final Map<ServerPlayer,Visit> visits=new WeakHashMap<>();
    private final Map<ServerPlayer,Long> lastOffer=new WeakHashMap<>();

    private static boolean loaded(ServerLevel l,BlockPos p){
        return l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    private static boolean context(ServerPlayer p){
        var l=p.serverLevel();
        return StoryConfig.DEEP_ECHO.get()&&EncounterCoordinator.context(p)&&p.onGround()
                &&DeepEchoSpace.observer(l,p.blockPosition(),pos->loaded(l,pos))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    private void cancel(ServerPlayer p){
        var v=visits.remove(p);
        if(v!=null)PacketDistributor.sendToPlayer(p,new DeepEchoPayload(v.origin(),v.turns(),false));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void broken(BlockEvent.BreakEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p)||e.getLevel()!=p.serverLevel())return;
        if(visits.containsKey(p)){cancel(p);samples.remove(p);pending.remove(p);return;}
        if(e.isCanceled()||!context(p)||!DeepEchoSpace.rock(e.getState())
                ||e.getPos().getY()>0||p.blockPosition().distSqr(e.getPos())>36
                ||!loaded(p.serverLevel(),e.getPos())||!DeepEchoLogic.canStart(p.serverLevel().getGameTime(),
                    lastOffer.getOrDefault(p,-1L))){
            samples.remove(p);pending.remove(p);return;
        }
        // BreakEvent is a pre-removal event. Confirm actual air on the following tick.
        if(pending.containsKey(p)){samples.remove(p);pending.remove(p);return;}
        pending.put(p,new Pending(e.getPos().immutable(),e.getState(),p.serverLevel().getGameTime()));
    }
    private void confirm(ServerPlayer p,long now){
        var candidate=pending.get(p);
        if(candidate==null||now==candidate.at())return;
        pending.remove(p);
        var level=p.serverLevel();
        if(now<candidate.at()||now-candidate.at()>2||!DeepEchoSpace.confirmedRemoval(level,candidate.pos(),candidate.before(),pos->loaded(level,pos))){
            samples.remove(p);return;
        }
        var prior=samples.get(p);
        if(prior==null||prior.anchor().distSqr(candidate.pos())>64)
            prior=new Sample(candidate.pos(),DeepEchoLogic.empty());
        var rhythm=DeepEchoLogic.sample(prior.rhythm(),candidate.at());
        samples.put(p,new Sample(rhythm.count()==1?candidate.pos():prior.anchor(),rhythm));
    }
    private static boolean sight(ServerPlayer p,BlockPos target){
        var l=p.serverLevel();var from=p.getEyePosition();var to=Vec3.atCenterOf(target.above());
        int minX=Math.min(p.blockPosition().getX(),target.getX())>>4;
        int maxX=Math.max(p.blockPosition().getX(),target.getX())>>4;
        int minZ=Math.min(p.blockPosition().getZ(),target.getZ())>>4;
        int maxZ=Math.max(p.blockPosition().getZ(),target.getZ())>>4;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++)
            if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return l.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()
                ==HitResult.Type.MISS;
    }
    private void offer(ServerPlayer p,Sample sample,long now){
        if(!EncounterCoordinator.mayOffer(p)||!HorizonEvents.outsideFacilities(p))return;
        var l=p.serverLevel();
        int turns=switch(p.getDirection()){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->0;};
        var anchor=p.blockPosition().immutable();
        for(int distance:new int[]{5,6,7})for(int side:new int[]{0,-2,2})for(int dy:new int[]{0,-1,1}){
            var at=DeepEchoSpace.at(anchor,turns,side,dy,distance);
            if(!DeepEchoSpace.clear(l,at,turns,pos->loaded(l,pos))||!sight(p,at))continue;
            if(!EncounterCoordinator.reserve(p,Kind.DEEP_ECHO))return;
            lastOffer.put(p,now);samples.remove(p);
            visits.put(p,new Visit(anchor,at,turns,sample.rhythm(),now,now-1,0));
            return;
        }
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){
            pending.remove(p);samples.remove(p);visits.remove(p);lastOffer.remove(p);
        }
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        if(!pending.containsKey(p)&&!samples.containsKey(p)&&!visits.containsKey(p))return;
        if(!context(p)){
            cancel(p);pending.remove(p);samples.remove(p);return;
        }
        long now=p.serverLevel().getGameTime();
        confirm(p,now);
        var v=visits.get(p);
        if(v!=null){advance(p,v,now);return;}
        var sample=samples.get(p);
        if(sample==null)return;
        if(DeepEchoLogic.expired(sample.rhythm(),now)||sample.anchor().distSqr(p.blockPosition())>144){
            samples.remove(p);return;
        }
        if(p.tickCount%10==0&&!pending.containsKey(p)&&DeepEchoLogic.ready(sample.rhythm(),now)){
            offer(p,sample,now);
            var started=visits.get(p);
            if(started!=null)advance(p,started,now);
        }
    }
    private void advance(ServerPlayer p,Visit v,long now){
        var l=p.serverLevel();
        long age=now-v.start();
        if(age<0||now-v.last()!=1||!EncounterCoordinator.active(p,Kind.DEEP_ECHO)
                ||v.anchor().distSqr(p.blockPosition())>9||v.origin().distSqr(p.blockPosition())<9
                ||(age%10==0&&!HorizonEvents.outsideFacilities(p))
                ||!DeepEchoSpace.clear(l,v.origin(),v.turns(),pos->loaded(l,pos))){
            cancel(p);return;
        }
        if(age>=DeepEchoLogic.cueAt(v.rhythm(),3)+DeepEchoLogic.VISUAL){
            cancel(p);
            p.displayClientMessage(Component.translatable("story.whileaway.deep_echo.end"),false);
            UmbraEvents.arm(p);
            return;
        }
        int cue=v.cue();
        if(cue<4&&age==DeepEchoLogic.cueAt(v.rhythm(),cue)){
            // Reproduce the two measured intervals, not a microphone recording.
            StoryEvents.sound(p,SoundEvents.STONE_HIT,SoundSource.BLOCKS,v.origin().above(),.40f);
            if(cue==0)p.displayClientMessage(Component.translatable("story.whileaway.deep_echo.repeat"),true);
            if(cue==3){
                PacketDistributor.sendToPlayer(p,new DeepEchoPayload(v.origin(),v.turns(),true));
                p.displayClientMessage(Component.translatable("story.whileaway.deep_echo.extra"),true);
            }
            cue++;
        }
        visits.put(p,new Visit(v.anchor(),v.origin(),v.turns(),v.rhythm(),v.start(),now,cue));
    }
}
