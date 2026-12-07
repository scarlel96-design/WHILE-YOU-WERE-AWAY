package io.github.whileaway;

import io.github.whileaway.content.KitchenNotebook;
import io.github.whileaway.content.KitchenObservation;
import io.github.whileaway.content.SupperEchoSpace;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.SupperEchoLogic;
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

/** Private service echo. No physical items, actors, forced camera or world changes. */
public final class SupperEchoEvents {
    private record Visit(KitchenObservation.Site site,ItemStack book,long start,long last){}
    private static final WeakHashMap<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean valid(ServerPlayer p,ItemStack book,KitchenObservation.Site s){
        if(!StoryConfig.SUPPER_ECHO.get()||!EncounterCoordinator.context(p)||p.getHealth()<8
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!KitchenNotebook.mayEcho(book,s)
                ||!SupperEchoSpace.inRoom(s,p.blockPosition()))return false;
        var l=p.serverLevel();
        return KitchenObservation.intact(l,s)&&KitchenObservation.furniture(l,s)
                &&SupperEchoSpace.clear(l,s,q->ListenerEvents.loaded(l,q))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean offer(ServerPlayer p,ItemStack book,KitchenObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p)||!valid(p,book,s))return false;
        long now=p.serverLevel().getGameTime();
        if(!SupperEchoLogic.canStart(now,LAST.getOrDefault(p,-1L))||!EncounterCoordinator.reserve(p,Kind.SUPPER))return false;
        ACTIVE.put(p,new Visit(s,book,now,now));LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,s.counter(),.20f);
        p.displayClientMessage(Component.translatable("story.whileaway.supper.begin"),true);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,boolean show){
        PacketDistributor.sendToPlayer(p,new SupperEchoPayload(v.site().origin(),v.site().turns(),v.start(),show));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        var s=v.site();
        switch(SupperEchoLogic.step(v.start(),v.last(),now,
                EncounterCoordinator.active(p,Kind.SUPPER)&&valid(p,v.book(),s))){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case SHOW -> {
                send(p,v,true);
                StoryEvents.sound(p,WhileAway.POST_SHELF_REPLY.get(),SoundSource.BLOCKS,s.at(3,2,9),.22f);
                p.displayClientMessage(Component.translatable("story.whileaway.supper.setting"),true);
            }
            case TABLE -> StoryEvents.sound(p,WhileAway.POST_AISLE_STEP.get(),SoundSource.BLOCKS,s.at(11,2,9),.25f);
            case SIGNAL -> {
                StoryEvents.sound(p,WhileAway.DISPATCH_DEPARTURE.get(),SoundSource.BLOCKS,s.counter(),.28f);
                p.displayClientMessage(Component.translatable("story.whileaway.supper.signal"),true);
            }
            case CLOSE -> {
                send(p,v,false);
                p.displayClientMessage(Component.translatable("story.whileaway.supper.close"),true);
            }
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(KitchenNotebook.recordEcho(p.serverLevel(),v.book(),s))KitchenNotebook.summary(p,v.book());
                return;
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(s,v.book(),v.start(),now));
    }
}
