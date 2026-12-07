package io.github.whileaway;

import io.github.whileaway.content.CollapseGeometry;
import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.DispatchNotebook.CollapseTrace;
import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.CollapseReturnLogic;
import io.github.whileaway.core.EmptyTrainLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional dusk encounter. Never creates a physical rail, vehicle or passenger. */
public final class EmptyTrainEvents {
    private record Visit(DispatchObservation.Site site,CollapseTrace trace,ItemStack book,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,Visit v){
        var l=p.serverLevel();var pos=p.blockPosition();
        return StoryConfig.EMPTY_TRAIN.get()&&EncounterCoordinator.context(p)
                &&(p.getMainHandItem()==v.book()||p.getOffhandItem()==v.book())
                &&v.site().equals(DispatchNotebook.completedSite(v.book()))
                &&v.trace().equals(DispatchNotebook.collapseTrace(v.book()))
                &&DispatchNotebook.mayRecordEmptyTrain(v.book())
                &&CollapseReturnLogic.near(v.trace().origin().distSqr(pos))
                &&ListenerEvents.loaded(l,pos)&&l.canSeeSky(pos.above())
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),m->m.getTarget()==p).isEmpty();
    }
    private static boolean clear(ServerPlayer p,Visit v){
        var l=p.serverLevel();return HorizonEvents.outsideFacilities(p)
                &&CollapseGeometry.clear(l,v.trace().origin(),v.trace().turns(),pos->ListenerEvents.loaded(l,pos));
    }
    public static boolean offer(ServerPlayer p,ItemStack book){
        if(!DispatchNotebook.mayRecordEmptyTrain(book)||ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p)
                ||!EmptyTrainLogic.dusk(p.serverLevel().getDayTime()))return false;
        var site=DispatchNotebook.completedSite(book);var trace=DispatchNotebook.collapseTrace(book);
        long now=p.serverLevel().getGameTime();
        var v=new Visit(site,trace,book,now,now);
        if(!EmptyTrainLogic.canStart(now,LAST.getOrDefault(p,-1L))||!eligible(p,v)||!clear(p,v)
                ||!EncounterCoordinator.reserve(p,Kind.EMPTY_TRAIN))return false;
        ACTIVE.put(p,v);LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.EXCAVATION_CART.get(),SoundSource.AMBIENT,
                HorizonGeometry.at(p.blockPosition(),trace.turns(),-3,2,5),.38f);
        p.displayClientMessage(Component.translatable("story.whileaway.empty_train.warning"),true);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new EmptyTrainPayload(v.trace().origin(),v.trace().turns(),v.start(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime(),age=now-v.start();
        boolean ok=EncounterCoordinator.active(p,Kind.EMPTY_TRAIN)&&eligible(p,v);
        if(ok&&(age%10==0||age==EmptyTrainLogic.WARNING||age==EmptyTrainLogic.TOTAL))ok=clear(p,v);
        switch(EmptyTrainLogic.step(v.start(),v.last(),now,ok)){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(DispatchNotebook.recordEmptyTrain(v.book(),v.site(),v.trace()))
                    p.displayClientMessage(Component.translatable("story.whileaway.empty_train.record"),false);
                return;
            }
            case APPEAR -> {
                send(p,v,true);
                StoryEvents.sound(p,WhileAway.DISPATCH_DEPARTURE.get(),SoundSource.AMBIENT,
                        HorizonGeometry.at(p.blockPosition(),v.trace().turns(),3,2,5),.45f);
                p.displayClientMessage(Component.translatable("story.whileaway.empty_train.appear"),true);
            }
            case SILENCE -> {
                send(p,v,false);
                p.displayClientMessage(Component.translatable("story.whileaway.empty_train.silence"),true);
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.trace(),v.book(),v.start(),now));
    }
}
