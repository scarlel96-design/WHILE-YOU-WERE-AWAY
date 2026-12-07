package io.github.whileaway;

import io.github.whileaway.content.ThresholdSpace;
import io.github.whileaway.core.ThresholdLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Wayfarer;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A familiar doorway sounds occupied, without changing the house or spawning a threat. */
public final class ThresholdEvents {
    private record Home(BlockPos bed,long last,ThresholdLogic.Habit habit){}
    private record Visit(BlockPos bed,ThresholdSpace.Door door,long start,long last){}
    private final WeakHashMap<ServerPlayer,Home> homes=new WeakHashMap<>();
    private final WeakHashMap<ServerPlayer,Visit> active=new WeakHashMap<>();
    private final WeakHashMap<ServerPlayer,Long> lastOffer=new WeakHashMap<>();
    static boolean loaded(ServerPlayer p,BlockPos at){return ListenerEvents.loaded(p.serverLevel(),at);}
    static BlockPos bed(ServerPlayer p){
        return Level.OVERWORLD.equals(p.getRespawnDimension())?p.getRespawnPosition():null;
    }
    static boolean context(ServerPlayer p){
        return StoryConfig.THRESHOLD.get()&&EncounterCoordinator.context(p)&&p.onGround()
                &&!p.isPassenger()&&p.getHealth()>=8
                &&p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty()
                &&p.serverLevel().getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    static boolean home(ServerPlayer p,BlockPos b){
        return b!=null&&b.equals(bed(p))&&b.distSqr(p.blockPosition())<=36
                &&ThresholdSpace.bed(p.serverLevel(),b,q->loaded(p,q))
                &&ThresholdSpace.roof(p.serverLevel(),b,q->loaded(p,q))
                &&ThresholdSpace.roof(p.serverLevel(),p.blockPosition(),q->loaded(p,q));
    }
    private static boolean valid(ServerPlayer p,Visit v){
        return context(p)&&ThresholdLogic.night(p.serverLevel().getDayTime())&&home(p,v.bed())&&EncounterCoordinator.active(p,Kind.THRESHOLD)
                &&v.door().lower().distSqr(p.blockPosition())<=25
                &&v.door().equals(ThresholdSpace.inspect(p.serverLevel(),v.door().lower(),p.blockPosition(),q->loaded(p,q)));
    }
    private void offer(ServerPlayer p,Home h,long now){
        if(!ThresholdLogic.night(p.serverLevel().getDayTime())
                ||!ThresholdLogic.canStart(now,lastOffer.getOrDefault(p,-1L))
                ||!EncounterCoordinator.mayOffer(p)||!home(p,h.bed())||!HorizonEvents.outsideFacilities(p))return;
        var door=ThresholdSpace.find(p.serverLevel(),p.blockPosition(),q->loaded(p,q));
        if(door==null||!EncounterCoordinator.reserve(p,Kind.THRESHOLD))return;
        active.put(p,new Visit(h.bed(),door,now,now));lastOffer.put(p,now);
        homes.put(p,new Home(h.bed(),now,ThresholdLogic.empty()));
        StoryEvents.sound(p,WhileAway.POST_AISLE_STEP.get(),SoundSource.BLOCKS,
                door.lower().relative(door.inside().getOpposite(),2),.33f);
        p.displayClientMessage(Component.translatable("story.whileaway.threshold.arrival"),true);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){homes.remove(p);active.remove(p);lastOffer.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        long now=p.serverLevel().getGameTime();
        var v=active.get(p);
        if(v!=null){
            var cue=ThresholdLogic.step(v.start(),v.last(),now,valid(p,v));
            switch(cue){
                case CANCEL -> {active.remove(p);return;}
                case KNOCK -> {
                    StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,v.door().lower(),.32f);
                    p.displayClientMessage(Component.translatable("story.whileaway.threshold.knock"),true);
                }
                case INSIDE -> {
                    StoryEvents.sound(p,WhileAway.POST_AISLE_STEP.get(),SoundSource.BLOCKS,v.door().lower().relative(v.door().inside()),.19f);
                    p.displayClientMessage(Component.translatable("story.whileaway.threshold.inside"),true);
                }
                case COMPLETE -> {active.remove(p);HomeEchoEvents.arm(p,v.bed(),v.door());p.displayClientMessage(Component.translatable("story.whileaway.threshold.end"),true);return;}
                case NONE -> {}
            }
            active.put(p,new Visit(v.bed(),v.door(),v.start(),now));return;
        }
        if(p.tickCount%ThresholdLogic.SAMPLE!=0)return;
        var b=bed(p);
        if(b==null||!StoryConfig.THRESHOLD.get()||!p.isAlive()||!p.level().dimension().equals(Level.OVERWORLD)
                ||p.isCreative()||p.isSpectator()){homes.remove(p);return;}
        var prior=homes.get(p);
        if(prior==null||!prior.bed().equals(b)||now-prior.last()!=ThresholdLogic.SAMPLE){
            homes.put(p,new Home(b.immutable(),now,ThresholdLogic.empty()));return;
        }
        double d=b.distSqr(p.blockPosition());
        boolean sheltered=context(p)&&home(p,b);
        var h=new Home(b.immutable(),now,ThresholdLogic.sample(prior.habit(),d,sheltered));
        homes.put(p,h);
        if(sheltered&&ThresholdLogic.ready(h.habit())&&p.tickCount%100==0)offer(p,h,now);
    }
}
