package io.github.whileaway;

import io.github.whileaway.content.ForestEchoSpace;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.ThicketLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Thicket;
import io.github.whileaway.entity.Wayfarer;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A bounded hostile encounter offered only after the woodland echo completes. */
public final class ThicketEvents {
    private static final WeakHashMap<ServerPlayer,Long> ARMED=new WeakHashMap<>();
    public static void arm(ServerPlayer p){
        if(StoryConfig.THICKET.get())ARMED.put(p,p.serverLevel().getGameTime());
    }
    public static boolean eligible(ServerPlayer p,Thicket self){
        var l=p.serverLevel();var pos=p.blockPosition();
        long day=Math.floorMod(l.getDayTime(),24000);
        return StoryConfig.THICKET.get()&&EncounterCoordinator.context(p)&&p.getHealth()>=8
                &&!p.isInvulnerable()&&!p.getAbilities().invulnerable&&!p.isPassenger()
                &&l.getDifficulty()!=Difficulty.PEACEFUL&&day>=11500&&day<=18000
                &&ListenerEvents.loaded(l,pos)&&l.getBiome(pos).is(BiomeTags.IS_FOREST)
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),
                    m->m!=self&&(m.getTarget()==p||m instanceof Thicket)).isEmpty()
                &&l.getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    public static boolean ground(ServerLevel l,BlockPos p){
        return ListenerEvents.safeGround(l,p)&&ForestEchoSpace.ground(l,p,q->ListenerEvents.loaded(l,q))
                &&!l.isOutsideBuildHeight(p.above(2))&&l.getBlockState(p.above(2)).isAir();
    }
    private static boolean offer(ServerPlayer p){
        if(!p.onGround()||p.isShiftKeyDown()||!EncounterCoordinator.mayOffer(p)
                ||!eligible(p,null)||!HorizonEvents.outsideFacilities(p))return false;
        var l=p.serverLevel();var origin=p.blockPosition();
        int turns=switch(p.getDirection()){case SOUTH->0;case WEST->1;case NORTH->2;case EAST->3;default->0;};
        for(int side:new int[]{-3,3,0})for(int distance:new int[]{9,11})for(int dy:new int[]{0,1,-1}){
            var at=HorizonGeometry.at(origin,turns,side,dy,distance);
            if(!ground(l,at)||!ListenerEvents.loadedCorridor(l,origin,at))continue;
            var mob=WhileAway.THICKET.get().create(l);
            if(mob==null)return false;
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,p.getYRot()+180,0);
            if(!l.noCollision(mob)||!l.isUnobstructed(mob)
                    ||!l.getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox()).isEmpty()
                    ||!mob.hasLineOfSight(p))continue;
            mob.bind(p,origin);
            if(!l.addFreshEntity(mob))continue;
            if(!EncounterCoordinator.reserve(p,Kind.THICKET)){mob.discard();return false;}
            StoryEvents.sound(p,WhileAway.THICKET_WARNING.get(),SoundSource.HOSTILE,at,.48f);
            var msg=Component.translatable("story.whileaway.thicket.warning");
            p.displayClientMessage(msg,false);p.displayClientMessage(msg,true);
            return true;
        }
        return false;
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e){
        if(e.getEntity() instanceof ServerPlayer p){ARMED.remove(p);io.github.whileaway.content.WoodlandTrace.forget(p);}
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        Long at=ARMED.get(p);if(at==null)return;
        long now=p.serverLevel().getGameTime();
        if(!StoryConfig.THICKET.get()||!EncounterCoordinator.context(p)||ThicketLogic.expired(now,at)){
            ARMED.remove(p);return;
        }
        if(p.tickCount%20==0&&ThicketLogic.armed(now,at)&&offer(p))ARMED.remove(p);
    }
}
