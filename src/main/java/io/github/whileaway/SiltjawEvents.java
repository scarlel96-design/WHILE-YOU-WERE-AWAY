package io.github.whileaway;

import io.github.whileaway.content.FishingEchoSpace;
import io.github.whileaway.content.SiltjawSpace;
import io.github.whileaway.core.SiltjawLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Siltjaw;
import io.github.whileaway.entity.Wayfarer;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The threat is offered only after an actual completed fishing anomaly and voluntary submersion. */
public final class SiltjawEvents {
    private record Arm(FishingEchoSpace.Line line,long at){}
    private static final WeakHashMap<ServerPlayer,Arm> ARMED=new WeakHashMap<>();
    public static void arm(ServerPlayer p,FishingEchoSpace.Line line){
        if(StoryConfig.SILTJAW.get()&&line!=null)ARMED.put(p,new Arm(line,p.serverLevel().getGameTime()));
    }
    private static boolean awayFromHome(ServerPlayer p){
        var bed=p.getRespawnPosition();
        return bed==null||!Level.OVERWORLD.equals(p.getRespawnDimension())||bed.distSqr(p.blockPosition())>1024;
    }
    public static boolean eligible(ServerPlayer p,Siltjaw self,FishingEchoSpace.Line line){
        var l=p.serverLevel();
        return StoryConfig.SILTJAW.get()&&EncounterCoordinator.context(p)&&p.getHealth()>=8
                &&p.getAirSupply()>=60&&!p.isPassenger()&&!p.isInvulnerable()&&!p.getAbilities().invulnerable
                &&l.getDifficulty()!=Difficulty.PEACEFUL&&awayFromHome(p)
                &&line.center().distSqr(p.blockPosition())<=100
                &&ListenerEvents.loaded(l,p.blockPosition())
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),
                    m->m!=self&&(m.getTarget()==p||m instanceof Siltjaw)).isEmpty()
                &&l.getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    private static boolean offer(ServerPlayer p,Arm a){
        var l=p.serverLevel();var line=a.line();
        if(!p.isUnderWater()||!EncounterCoordinator.mayOffer(p)||!eligible(p,null,line)
                ||!HorizonEvents.outsideFacilities(p)||!SiltjawSpace.clear(l,line,q->ListenerEvents.loaded(l,q)))return false;
        double first=SiltjawSpace.project(line,p.position())>=0?-3:3;
        for(double across:new double[]{first,-first}){
            var pos=SiltjawSpace.at(line,across);
            double distance=p.position().distanceToSqr(pos);
            if(distance<16||distance>81)continue;
            var mob=WhileAway.SILTJAW.get().create(l);
            if(mob==null)return false;
            mob.moveTo(pos.x,pos.y,pos.z,p.getYRot()+180,0);
            if(!ListenerEvents.loadedCorridor(l,p.blockPosition(),mob.blockPosition())
                    ||!l.noCollision(mob)||!l.isUnobstructed(mob)
                    ||!l.getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox()).isEmpty()
                    ||!mob.hasLineOfSight(p))continue;
            mob.bind(p,line,across);
            if(!l.addFreshEntity(mob))continue;
            if(!EncounterCoordinator.reserve(p,Kind.SILTJAW)){mob.discard();return false;}
            StoryEvents.sound(p,WhileAway.WEATHER_REVERSE.get(),SoundSource.HOSTILE,mob.blockPosition(),.45f);
            var msg=Component.translatable("story.whileaway.siltjaw.warning");
            p.displayClientMessage(msg,false);p.displayClientMessage(msg,true);
            return true;
        }
        return false;
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p)ARMED.remove(p);
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var a=ARMED.get(p);if(a==null)return;
        long now=p.serverLevel().getGameTime();
        if(!StoryConfig.SILTJAW.get()||!EncounterCoordinator.context(p)||SiltjawLogic.expired(now,a.at())
                ||a.line().center().distSqr(p.blockPosition())>576){ARMED.remove(p);return;}
        if(p.tickCount%20==0&&SiltjawLogic.armed(now,a.at())&&offer(p,a))ARMED.remove(p);
    }
}
