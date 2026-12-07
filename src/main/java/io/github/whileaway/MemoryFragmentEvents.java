package io.github.whileaway;

import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.content.MemoryFragmentNotebook;
import io.github.whileaway.content.MemoryFragmentSpace;
import io.github.whileaway.core.MemoryFragmentLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Optional presentation anchored to the same completed archive. No scene lease or teleport. */
public final class MemoryFragmentEvents {
    private record Visit(DispatchObservation.Site site,ItemStack book,long start,long last){}
    private static final WeakHashMap<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,ItemStack book,DispatchObservation.Site site){
        if(!StoryConfig.MEMORY_FRAGMENT.get()||!EncounterCoordinator.context(p)||p.getHealth()<8
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!site.equals(DispatchNotebook.completedSite(book)))return false;
        var l=p.serverLevel();var pos=p.blockPosition();var center=MemoryFragmentSpace.center(site);
        double distance=center.distSqr(pos);
        return distance>=9&&distance<=36&&Math.abs(pos.getY()-center.getY())<=1
                &&DispatchObservation.matches(l,site)&&MemoryFragmentSpace.clear(l,site,q->ListenerEvents.loaded(l,q))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean read(ServerPlayer p,ItemStack book,DispatchObservation.Site site,BlockPos pos){
        if(!p.isShiftKeyDown()||!pos.equals(site.departure())||!site.equals(DispatchNotebook.completedSite(book)))return false;
        if(MemoryFragmentNotebook.recorded(book,site)){MemoryFragmentNotebook.summary(p,book);return true;}
        long now=p.serverLevel().getGameTime();
        if(ACTIVE.containsKey(p)||!eligible(p,book,site)||!EncounterCoordinator.mayOffer(p)
                ||!MemoryFragmentLogic.canStart(now,LAST.getOrDefault(p,-1L))||!EncounterCoordinator.reserve(p,Kind.MEMORY_FRAGMENT)){
            p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.unavailable"),false);return true;
        }
        ACTIVE.put(p,new Visit(site,book,now,now));LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.DISPATCH_DEPARTURE.get(),SoundSource.BLOCKS,site.lamp(0),.24f);
        p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.begin"),true);
        return true;
    }
    private static void send(ServerPlayer p,Visit v,boolean active){
        PacketDistributor.sendToPlayer(p,new MemoryFragmentPayload(v.site().origin(),v.site().turns(),v.start(),active));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        var cue=MemoryFragmentLogic.step(v.start(),v.last(),now,
                EncounterCoordinator.active(p,Kind.MEMORY_FRAGMENT)&&eligible(p,v.book(),v.site()));
        switch(cue){
            case CANCEL -> {ACTIVE.remove(p);send(p,v,false);return;}
            case SHOW -> {
                send(p,v,true);
                p.displayClientMessage(Component.translatable("story.whileaway.opening.rail"),true);
                StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,MemoryFragmentSpace.center(v.site()),.25f);
            }
            case GAP -> {
                send(p,v,false);
                p.displayClientMessage(Component.translatable("story.whileaway.opening.gap"),true);
                StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.AMBIENT,MemoryFragmentSpace.center(v.site()),.22f);
            }
            case VOICE -> p.displayClientMessage(Component.translatable("story.whileaway.opening.voice"),true);
            case RECOVER -> p.displayClientMessage(Component.translatable("story.whileaway.memory_fragment.recover"),true);
            case COMPLETE -> {
                ACTIVE.remove(p);send(p,v,false);
                if(MemoryFragmentNotebook.record(v.book(),v.site()))MemoryFragmentNotebook.summary(p,v.book());
                return;
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),v.start(),now));
    }
}
