package io.github.whileaway;

import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.core.DispatchEchoLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A private optional echo. No physical signal change, damage or forced view. */
public final class DispatchEchoEvents {
    private record Visit(DispatchObservation.Site site,ItemStack book,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean eligible(ServerPlayer p,ItemStack book,DispatchObservation.Site site){
        if(!StoryConfig.DISPATCH_ECHO.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)
                ||DispatchNotebook.flags(book,site)!=7||DispatchNotebook.echoCompleted(book,site))return false;
        var pos=p.blockPosition();var center=site.at(6,1,6);
        if(Math.abs(pos.getX()-center.getX())>5||Math.abs(pos.getZ()-center.getZ())>5
                ||pos.getY()<center.getY()||pos.getY()>center.getY()+2)return false;
        return DispatchObservation.matches(p.serverLevel(),site)
                &&p.serverLevel().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),
                    m->m.getTarget()==p).isEmpty();
    }
    public static boolean offer(ServerPlayer p,ItemStack book,DispatchObservation.Site site){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p)||!eligible(p,book,site))return false;
        long now=p.serverLevel().getGameTime();
        if(!DispatchEchoLogic.canStart(now,LAST.getOrDefault(p,-1L))
                ||!EncounterCoordinator.reserve(p,Kind.DISPATCH))return false;
        ACTIVE.put(p,new Visit(site,book,now,now));LAST.put(p,now);
        StoryEvents.sound(p,SoundEvents.CHAIN_HIT,SoundSource.BLOCKS,site.lamp(0),.42f);
        cue(p,"echo_warning");
        return true;
    }
    private static void cue(ServerPlayer p,String name){
        p.displayClientMessage(Component.translatable("story.whileaway.dispatch."+name),true);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        boolean valid=EncounterCoordinator.active(p,Kind.DISPATCH)&&eligible(p,v.book(),v.site());
        var cue=DispatchEchoLogic.step(v.start(),v.last(),now,valid);
        switch(cue){
            case CANCEL -> {ACTIVE.remove(p);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);
                if(DispatchNotebook.completeEcho(v.book(),v.site()))
                    p.displayClientMessage(Component.translatable("story.whileaway.dispatch.echo_record"),false);
                return;
            }
            case REPLY -> {
                StoryEvents.sound(p,WhileAway.KNOCK.get(),SoundSource.BLOCKS,v.site().lamp(1),.46f);
                cue(p,"echo_return");
            }
            case ABSENT -> {
                var lamp=v.site().lamp(1);
                p.serverLevel().sendParticles(p,ParticleTypes.SMOKE,false,
                        lamp.getX()+.5,lamp.getY()+1.05,lamp.getZ()+.5,6,.12,.18,.12,.01);
                StoryEvents.sound(p,SoundEvents.CHAIN_HIT,SoundSource.BLOCKS,lamp,.32f);
                cue(p,"echo_absent");
            }
            case RECOVERY -> cue(p,"echo_recovery");
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),v.start(),now));
    }
}
