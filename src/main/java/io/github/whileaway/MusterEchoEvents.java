package io.github.whileaway;

import io.github.whileaway.content.MusterNotebook;
import io.github.whileaway.content.MusterObservation;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.MusterEchoLogic;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Owner-only sounds and short-lived dust traces on the intact E-02 route. */
public final class MusterEchoEvents {
    private record Visit(MusterObservation.Site site,ItemStack book,long start,long last){}
    private static final WeakHashMap<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();

    public static boolean inRoom(MusterObservation.Site s,BlockPos p){
        if(s==null||s.turns()<0||s.turns()>3)return false;
        var center=s.at(6,1,7);
        long dx=Math.abs((long)p.getX()-center.getX()),dz=Math.abs((long)p.getZ()-center.getZ());
        boolean even=s.turns()%2==0;
        return dx<=(even?5:6)&&dz<=(even?6:5)&&p.getY()>=center.getY()&&p.getY()<=center.getY()+2;
    }
    private static boolean valid(ServerPlayer p,ItemStack book,MusterObservation.Site s){
        if(!StoryConfig.MUSTER_ECHO.get()||!EncounterCoordinator.context(p)||p.getHealth()<8
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)||!MusterNotebook.mayEcho(book,s)
                ||!inRoom(s,p.blockPosition()))return false;
        var l=p.serverLevel();
        return MusterObservation.intact(l,s)&&MusterObservation.markers(l,s)
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    public static boolean offer(ServerPlayer p,ItemStack book,MusterObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p)||!valid(p,book,s))return false;
        long now=p.serverLevel().getGameTime();
        if(!MusterEchoLogic.canStart(now,LAST.getOrDefault(p,-1L))||!EncounterCoordinator.reserve(p,Kind.MUSTER))return false;
        ACTIVE.put(p,new Visit(s,book,now,now));LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.POST_WOOD_KNOCK.get(),SoundSource.BLOCKS,s.entry(),.20f);
        p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.begin"),true);
        return true;
    }
    private static void trace(ServerPlayer p,MusterObservation.Site s,int z,SoundEvent event,float gain){
        var pos=s.at(6,1,z);
        StoryEvents.sound(p,event,SoundSource.BLOCKS,pos,gain);
        // Send only to the observing player. Respect normal particle distance and settings.
        p.serverLevel().sendParticles(p,ParticleTypes.ASH,false,pos.getX()+.5,pos.getY()+.10,pos.getZ()+.5,7,.16,.04,.16,0.0);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();var s=v.site();
        switch(MusterEchoLogic.step(v.start(),v.last(),now,EncounterCoordinator.active(p,Kind.MUSTER)&&valid(p,v.book(),s))){
            case CANCEL -> {ACTIVE.remove(p);return;}
            case FIRST -> {
                trace(p,s,3,WhileAway.POST_AISLE_STEP.get(),.25f);
                p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.approach"),true);
            }
            case MID -> trace(p,s,7,WhileAway.POST_AISLE_STEP.get(),.22f);
            case FAR -> trace(p,s,11,WhileAway.POST_AISLE_STEP.get(),.28f);
            case REPLY -> {
                trace(p,s,11,WhileAway.DISPATCH_DEPARTURE.get(),.23f);
                p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.reply"),true);
            }
            case RETURN -> trace(p,s,4,WhileAway.WEATHER_HUSH.get(),.19f);
            case SILENCE -> p.displayClientMessage(Component.translatable("story.whileaway.muster_echo.silence"),true);
            case COMPLETE -> {
                ACTIVE.remove(p);
                if(MusterNotebook.recordEcho(p.serverLevel(),v.book(),s))MusterNotebook.summary(p,v.book());
                return;
            }
            case NONE -> {}
        }
        ACTIVE.put(p,new Visit(s,v.book(),v.start(),now));
    }
}
