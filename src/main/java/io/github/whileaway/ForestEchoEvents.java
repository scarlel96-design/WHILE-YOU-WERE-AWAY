package io.github.whileaway;

import io.github.whileaway.content.ForestEchoSpace;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.ForestEchoLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional woodland encounter. Does not spawn an entity or write world data. */
public final class ForestEchoEvents {
    private record Trail(Vec3 pos,long at,ForestEchoLogic.Walk walk){}
    private record Visit(BlockPos anchor,BlockPos gap,int turns,long start,long last){}
    private final Map<ServerPlayer,Trail> trails=new WeakHashMap<>();
    private final Map<ServerPlayer,Visit> visits=new WeakHashMap<>();
    private final Map<ServerPlayer,Long> lastOffer=new WeakHashMap<>();
    private static boolean loaded(ServerPlayer p,BlockPos pos){
        return p.serverLevel().getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)!=null;
    }
    private static boolean context(ServerPlayer p){
        var l=p.serverLevel();var pos=p.blockPosition();
        return StoryConfig.FOREST_ECHO.get()&&EncounterCoordinator.context(p)&&p.onGround()
                &&!p.isPassenger()&&loaded(p,pos)&&ForestEchoLogic.dusk(l.getDayTime())
                &&l.getBiome(pos).is(BiomeTags.IS_FOREST)
                &&ForestEchoSpace.ground(l,pos,q->loaded(p,q))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),m->m.getTarget()==p).isEmpty();
    }
    private static boolean clear(ServerPlayer p,BlockPos gap,int turns){
        return ForestEchoSpace.clear(p.serverLevel(),gap,turns,q->loaded(p,q));
    }
    private static boolean sight(ServerPlayer p,BlockPos gap){
        var pos=p.blockPosition();var l=p.serverLevel();
        for(int x=Math.min(pos.getX(),gap.getX())>>4;x<=(Math.max(pos.getX(),gap.getX())>>4);x++)
            for(int z=Math.min(pos.getZ(),gap.getZ())>>4;z<=(Math.max(pos.getZ(),gap.getZ())>>4);z++)
                if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return l.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(gap.above()),ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }
    private void offer(ServerPlayer p,long now){
        if(!EncounterCoordinator.mayOffer(p)||!HorizonEvents.outsideFacilities(p))return;
        var anchor=p.blockPosition().immutable();
        int facing=switch(p.getDirection()){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->0;};
        for(int side:new int[]{-4,4,0})for(int distance:new int[]{7,9,11}){
            var gap=HorizonGeometry.at(anchor,facing,side,0,-distance);
            int turns=(facing+2)%4;
            if(!clear(p,gap,turns)||!sight(p,gap))continue;
            if(!EncounterCoordinator.reserve(p,Kind.FOREST_ECHO))return;
            visits.put(p,new Visit(anchor,gap,turns,now,now));lastOffer.put(p,now);
            StoryEvents.sound(p,SoundEvents.GRASS_STEP,SoundSource.BLOCKS,gap,.38f);
            p.displayClientMessage(Component.translatable("story.whileaway.forest_echo.stop"),true);
            return;
        }
    }
    private void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new ForestEchoPayload(v.gap(),v.turns(),v.start(),active));
    }
    private void cancel(ServerPlayer p){
        var v=visits.remove(p);if(v!=null)send(p,v,false);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){visits.remove(p);trails.remove(p);lastOffer.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        long now=p.serverLevel().getGameTime();var v=visits.get(p);
        if(v!=null){
            boolean valid=context(p)&&EncounterCoordinator.active(p,Kind.FOREST_ECHO)
                    &&v.anchor().distSqr(p.blockPosition())<=16&&v.gap().distSqr(p.blockPosition())>=16
                    &&clear(p,v.gap(),v.turns());
            if(valid&&(now-v.start())%10==0)valid=HorizonEvents.outsideFacilities(p);
            var cue=ForestEchoLogic.step(v.start(),v.last(),now,valid);
            switch(cue){
                case CANCEL -> {cancel(p);return;}
                case FIRST -> StoryEvents.sound(p,SoundEvents.GRASS_STEP,SoundSource.BLOCKS,
                        HorizonGeometry.at(v.gap(),v.turns(),-1,0,0),.42f);
                case SECOND -> {
                    StoryEvents.sound(p,WhileAway.POST_AISLE_STEP.get(),SoundSource.AMBIENT,v.gap(),.35f);
                    p.displayClientMessage(Component.translatable("story.whileaway.forest_echo.follow"),true);
                }
                case APPEAR -> {
                    if(!sight(p,v.gap())){cancel(p);return;}
                    send(p,v,true);
                    StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.AMBIENT,v.gap().above(),.26f);
                    p.displayClientMessage(Component.translatable("story.whileaway.forest_echo.appear"),true);
                }
                case HIDE -> send(p,v,false);
                case COMPLETE -> {
                    cancel(p);ThicketEvents.arm(p);p.displayClientMessage(Component.translatable("story.whileaway.forest_echo.end"),true);return;
                }
                case NONE -> {}
            }
            visits.put(p,new Visit(v.anchor(),v.gap(),v.turns(),v.start(),now));return;
        }
        if(p.tickCount%ForestEchoLogic.SAMPLE!=0)return;
        if(!ForestEchoLogic.canStart(now,lastOffer.getOrDefault(p,-1L))||!context(p)
                ||!EncounterCoordinator.mayOffer(p)){trails.remove(p);return;}
        var prior=trails.get(p);var pos=p.position();
        if(prior==null||now-prior.at()!=ForestEchoLogic.SAMPLE){
            trails.put(p,new Trail(pos,now,ForestEchoLogic.empty()));return;
        }
        double distance=Math.sqrt(pos.distanceToSqr(prior.pos()));
        var walk=ForestEchoLogic.sample(prior.walk(),distance,Math.abs(pos.y-prior.pos().y)<=1);
        if(ForestEchoLogic.ready(walk)){trails.remove(p);offer(p,now);}
        else trails.put(p,new Trail(pos,now,walk));
    }
}
