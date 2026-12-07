package io.github.whileaway;

import io.github.whileaway.content.DeepEchoSpace;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.UmbraLogic;
import io.github.whileaway.entity.Umbra;
import io.github.whileaway.entity.Wayfarer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Optional follow-up to the deep echo. No normal mob spawn or permanent actor. */
public final class UmbraEvents {
    private record Opportunity(BlockPos anchor,long after,long until){}
    private static final Map<ServerPlayer,Opportunity> OPPORTUNITIES=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    public static void arm(ServerPlayer p){
        long now=p.serverLevel().getGameTime();
        if(now<0||now>Long.MAX_VALUE-1200||!StoryConfig.UMBRA.get())return;
        OPPORTUNITIES.put(p,new Opportunity(p.blockPosition().immutable(),now+400,now+1200));
    }
    public static boolean loaded(ServerLevel l,BlockPos p){return ListenerEvents.loaded(l,p);}
    public static boolean loadedBetween(ServerLevel l,BlockPos a,BlockPos b){
        for(int x=Math.min(a.getX(),b.getX())>>4;x<=Math.max(a.getX(),b.getX())>>4;x++)
            for(int z=Math.min(a.getZ(),b.getZ())>>4;z<=Math.max(a.getZ(),b.getZ())>>4;z++)
                if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    public static int light(ServerLevel l,BlockPos p){
        if(!loaded(l,p))return 15;
        return Math.max(l.getBrightness(LightLayer.BLOCK,p),l.getBrightness(LightLayer.BLOCK,p.above()));
    }
    public static boolean safeGround(ServerLevel l,BlockPos p){
        return loaded(l,p)&&ListenerEvents.safeGround(l,p)
                &&DeepEchoSpace.rock(l.getBlockState(p.below()))
                &&!l.canSeeSky(p.above())&&p.getY()<=0;
    }
    public static boolean eligible(ServerPlayer p,Umbra self){
        var l=p.serverLevel();
        return StoryConfig.UMBRA.get()&&EncounterCoordinator.context(p)
                &&p.getHealth()>=8&&!p.isInvulnerable()&&!p.getAbilities().invulnerable
                &&l.getDifficulty()!=Difficulty.PEACEFUL
                &&DeepEchoSpace.observer(l,p.blockPosition(),pos->loaded(l,pos))
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),
                    m->m!=self&&(m.getTarget()==p||m instanceof Umbra)).isEmpty()
                &&l.getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    private static boolean offer(ServerPlayer p){
        if(!EncounterCoordinator.mayOffer(p)||!eligible(p,null)||!p.onGround()
                ||!HorizonEvents.outsideFacilities(p))return false;
        var l=p.serverLevel();long now=l.getGameTime(),last=LAST.getOrDefault(p,-1L);
        if(last>=0&&(now<last||now-last<UmbraLogic.COOLDOWN))return false;
        if(light(l,p.blockPosition())>4)return false;
        var origin=p.blockPosition();var front=p.getDirection();
        for(int distance:new int[]{7,8,9})for(int side:new int[]{0,-2,2})for(int dy:new int[]{0,1,-1}){
            var at=origin.relative(front,distance).relative(front.getClockWise(),side).offset(0,dy,0);
            if(!safeGround(l,at)||light(l,at)>4||!loadedBetween(l,origin,at))continue;
            var mob=WhileAway.UMBRA.get().create(l);
            if(mob==null)return false;
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,p.getYRot()+180,0);
            if(!l.noCollision(mob)||!l.isUnobstructed(mob)
                    ||!l.getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox()).isEmpty()
                    ||!mob.hasLineOfSight(p))continue;
            mob.bind(p,origin);
            if(!l.addFreshEntity(mob))continue;
            if(!EncounterCoordinator.reserve(p,Kind.UMBRA)){mob.discard();return false;}
            LAST.put(p,now);
            StoryEvents.sound(p,WhileAway.UMBRA_WARNING.get(),SoundSource.HOSTILE,at,.65f);
            var warning=Component.translatable("story.whileaway.umbra.warning");
            p.displayClientMessage(warning,false);p.displayClientMessage(warning,true);
            return true;
        }
        return false;
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var opportunity=OPPORTUNITIES.get(p);
        if(opportunity==null)return;
        long now=p.serverLevel().getGameTime();
        if(now>opportunity.until()||now<opportunity.after()-400
                ||!eligible(p,null)||opportunity.anchor().distSqr(p.blockPosition())>144){
            OPPORTUNITIES.remove(p);return;
        }
        if(now>=opportunity.after()&&p.tickCount%20==0&&offer(p))OPPORTUNITIES.remove(p);
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getEntity() instanceof ServerPlayer p){OPPORTUNITIES.remove(p);LAST.remove(p);}
    }
}
