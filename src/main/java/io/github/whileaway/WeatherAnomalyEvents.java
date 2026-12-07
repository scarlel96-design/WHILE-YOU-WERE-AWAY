package io.github.whileaway;

import io.github.whileaway.content.WeatherObservation;
import io.github.whileaway.content.WeatherNotebook;
import io.github.whileaway.core.WeatherAnomalyLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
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

/** Private observation room anomaly. No equipment, time, weather or terrain writes. */
public final class WeatherAnomalyEvents {
    private record Visit(WeatherObservation.Site site,ItemStack book,int initial,long start,long last){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static int reading(ServerPlayer p,ItemStack book,WeatherObservation.Site s){
        if(!StoryConfig.WEATHER_ANOMALY.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)
                ||!WeatherNotebook.mayObserve(book,s))return -1;
        var pos=p.blockPosition();var center=s.at(6,1,6);
        if(Math.abs(pos.getX()-center.getX())>5||Math.abs(pos.getZ()-center.getZ())>5
                ||pos.getY()<center.getY()||pos.getY()>center.getY()+2)return -1;
        var l=p.serverLevel();
        if(!WeatherObservation.intact(l,s)||!WeatherObservation.roomClear(l,s)
                ||!l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty())return -1;
        return WeatherObservation.detectorPower(l,s);
    }
    public static boolean offer(ServerPlayer p,ItemStack book,WeatherObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        int initial=reading(p,book,s);
        if(initial<0||!WeatherAnomalyLogic.canStart(now,LAST.getOrDefault(p,-1L))
                ||!EncounterCoordinator.reserve(p,Kind.WEATHER))return false;
        ACTIVE.put(p,new Visit(s,book,initial,now,now));LAST.put(p,now);
        StoryEvents.sound(p,WhileAway.AFTERIMAGE_WARNING.get(),SoundSource.BLOCKS,s.detector(),.30f);
        p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_warning",initial),true);
        return true;
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime(),age=now-v.start();
        int last=EncounterCoordinator.active(p,Kind.WEATHER)?reading(p,v.book(),v.site()):-1;
        switch(WeatherAnomalyLogic.step(v.start(),v.last(),now,last>=0)){
            case CANCEL -> {ACTIVE.remove(p);return;}
            case COMPLETE -> {
                ACTIVE.remove(p);
                if(WeatherNotebook.recordAnomaly(v.book(),v.site(),v.initial(),last))
                    p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_record",v.initial(),last),false);
                return;
            }
            case RISE -> {
                StoryEvents.sound(p,WhileAway.HORIZON_TENSION.get(),SoundSource.AMBIENT,v.site().at(6,3,6),.34f);
                p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_rise"),true);
            }
            case HUSH -> {
                StoryEvents.sound(p,WhileAway.AFTERIMAGE_WITHDRAW.get(),SoundSource.AMBIENT,v.site().at(6,3,6),.28f);
                p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_hush"),true);
            }
            case RECOVER -> p.displayClientMessage(Component.translatable("story.whileaway.weather.anomaly_recovery"),true);
            case NONE -> {}
        }
        if(WeatherAnomalyLogic.pulse(age)&&now!=v.last()){
            var at=v.site().at(6,1,6);
            p.serverLevel().sendParticles(p,ParticleTypes.SMOKE,false,at.getX()+.5,
                    at.getY()+WeatherAnomalyLogic.height(age),at.getZ()+.5,4,.30,.04,.30,.005);
        }
        ACTIVE.put(p,new Visit(v.site(),v.book(),v.initial(),v.start(),now));
    }
}
