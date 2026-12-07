package io.github.whileaway;

import io.github.whileaway.content.PostNotebook;
import io.github.whileaway.content.PostObservation;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.PostEchoLogic;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Private postal echo. Never opens containers or changes world blocks. */
public final class PostEchoEvents {
    private record Visit(PostObservation.Site site,ItemStack book,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean valid(ServerPlayer p,ItemStack book,PostObservation.Site s){
        if(!StoryConfig.POST_ECHO.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)
                ||!PostNotebook.mayEcho(book,s))return false;
        var pos=p.blockPosition();var center=s.at(7,1,7);
        if(Math.abs((long)pos.getX()-center.getX())>6||Math.abs((long)pos.getZ()-center.getZ())>6
                ||pos.getY()<center.getY()||pos.getY()>center.getY()+2)return false;
        var l=p.serverLevel();
        return PostObservation.echoReady(l,s)
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean offer(ServerPlayer p,ItemStack book,PostObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        if(!PostEchoLogic.canStart(now,LAST.getOrDefault(p,-1L))||!valid(p,book,s)
                ||!EncounterCoordinator.reserve(p,Kind.POST))return false;
        ACTIVE.put(p,new Visit(s,book,now,now));LAST.put(p,now);
        p.displayClientMessage(Component.translatable("story.whileaway.post.echo_begin"),true);
        return true;
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        switch(PostEchoLogic.step(v.start(),v.last(),now,
                EncounterCoordinator.active(p,Kind.POST)&&valid(p,v.book(),v.site()))){
            case CANCEL -> {ACTIVE.remove(p);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);
                if(PostNotebook.recordEcho(v.book(),v.site()))
                    p.displayClientMessage(Component.translatable("story.whileaway.post.echo_record"),false);
                return;
            }
            case LEFT -> StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,v.site().leftBarrel(),.27f);
            case RIGHT -> StoryEvents.sound(p,WhileAway.POST_SHELF_REPLY.get(),SoundSource.BLOCKS,v.site().rightBarrel(),.33f);
            case CENTER -> {
                var at=v.site().at(7,1,8);
                StoryEvents.sound(p,WhileAway.POST_AISLE_STEP.get(),SoundSource.AMBIENT,at,.30f);
                p.serverLevel().sendParticles(p,ParticleTypes.SMOKE,false,at.getX()+.5,at.getY()+.35,at.getZ()+.5,8,.25,.12,.25,.01);
                p.displayClientMessage(Component.translatable("story.whileaway.post.echo_center"),true);
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),v.start(),now));
    }
}
