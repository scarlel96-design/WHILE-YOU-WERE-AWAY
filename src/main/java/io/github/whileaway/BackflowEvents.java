package io.github.whileaway;

import io.github.whileaway.content.WaterworksObservation;
import io.github.whileaway.content.WaterworksNotebook;
import io.github.whileaway.core.BackflowLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Private reverse-flow illusion. No physical fluid, entity or terrain changes. */
public final class BackflowEvents {
    private static final DustParticleOptions WATER=new DustParticleOptions(new Vector3f(.19f,.46f,.64f),.85f);
    private static final DustParticleOptions GLINT=new DustParticleOptions(new Vector3f(.65f,.82f,.87f),.48f);
    private record Visit(WaterworksObservation.Site site,ItemStack book,BackflowLogic.State state,Vec3 previous){}
    private static final Map<ServerPlayer,Visit> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private static boolean valid(ServerPlayer p,ItemStack book,WaterworksObservation.Site s){
        if(!StoryConfig.BACKFLOW.get()||!EncounterCoordinator.context(p)
                ||(p.getMainHandItem()!=book&&p.getOffhandItem()!=book)
                ||!WaterworksNotebook.mayObserveBackflow(book,s))return false;
        var pos=p.blockPosition();var center=s.at(5,1,5);
        if(Math.abs((long)pos.getX()-center.getX())>4||Math.abs((long)pos.getZ()-center.getZ())>4
                ||pos.getY()<center.getY()||pos.getY()>center.getY()+2)return false;
        var l=p.serverLevel();
        return WaterworksObservation.flowClear(l,s)
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),m->m.getTarget()==p).isEmpty();
    }
    private static boolean aisle(ServerPlayer p,WaterworksObservation.Site s){
        var pos=p.blockPosition();
        for(int x=4;x<=6;x++)for(int z=1;z<=9;z++){
            if(pos.equals(s.at(x,1,z)))return true;
        }
        return false;
    }
    public static boolean offer(ServerPlayer p,ItemStack book,WaterworksObservation.Site s){
        if(ACTIVE.containsKey(p)||!EncounterCoordinator.mayOffer(p))return false;
        long now=p.serverLevel().getGameTime();
        if(!BackflowLogic.canStart(now,LAST.getOrDefault(p,-1L))||!valid(p,book,s)
                ||!EncounterCoordinator.reserve(p,Kind.BACKFLOW))return false;
        ACTIVE.put(p,new Visit(s,book,BackflowLogic.begin(now),p.position()));LAST.put(p,now);
        p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_wait"),true);
        return true;
    }
    private static void particles(ServerPlayer p,WaterworksObservation.Site s,long age){
        if(age%2!=0)return;
        var start=Vec3.atCenterOf(s.outlet());
        var end=Vec3.atCenterOf(s.inlet());
        var l=p.serverLevel();
        for(int stream=0;stream<3;stream++){
            var point=BackflowLogic.point(age,stream);if(point==null)continue;
            var pos=start.lerp(end,point.progress()).add(0,point.height(),0);
            l.sendParticles(p,WATER,false,pos.x,pos.y,pos.z,1,0,0,0,0);
            l.sendParticles(p,GLINT,false,pos.x,pos.y+.08,pos.z,1,0,0,0,0);
        }
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ACTIVE.remove(p);LAST.remove(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var v=ACTIVE.get(p);if(v==null)return;
        long now=p.serverLevel().getGameTime();
        boolean still=aisle(p,v.site())&&p.position().distanceToSqr(v.previous())<=.002025;
        var step=BackflowLogic.step(v.state(),now,
                EncounterCoordinator.active(p,Kind.BACKFLOW)&&valid(p,v.book(),v.site()),still);
        switch(step.cue()){
            case CANCEL -> {ACTIVE.remove(p);return;}
            case BEGIN -> {
                StoryEvents.sound(p,WhileAway.WEATHER_INSTRUMENT.get(),SoundSource.BLOCKS,v.site().outlet(),.26f);
                p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_begin"),true);
            }
            case REVERSE -> {
                StoryEvents.sound(p,WhileAway.WEATHER_REVERSE.get(),SoundSource.AMBIENT,v.site().at(5,2,5),.32f);
                p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_reverse"),true);
            }
            case SETTLE -> {
                StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.BLOCKS,v.site().inlet(),.24f);
                p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_settle"),true);
            }
            case COMPLETE -> {
                ACTIVE.remove(p);
                if(WaterworksNotebook.recordBackflow(p.serverLevel(),v.book(),v.site()))
                    p.displayClientMessage(Component.translatable("story.whileaway.waterworks.backflow_record"),false);
                return;
            }
            case NONE -> {}
        }
        if(step.state().flowStart()>=0&&now!=v.state().last())
            particles(p,v.site(),now-step.state().flowStart());
        ACTIVE.put(p,new Visit(v.site(),v.book(),step.state(),p.position()));
    }
}
