package io.github.whileaway;

import io.github.whileaway.content.RailSurveyKit;
import io.github.whileaway.content.ShelterNotebook;
import io.github.whileaway.core.ListenerLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Listener;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;

/** Explicit survey contact only; no natural spawning or canonical actor changes. */
public final class ListenerEvents {
    private static final Map<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private ListenerEvents(){}
    public static boolean eligible(ServerPlayer p,Listener self){
        var l=p.serverLevel();
        return !HorizonEvents.activeFor(p)&&p.isAlive()&&!p.isCreative()&&!p.isSpectator()&&!p.isSleeping()
                &&!p.isInvulnerable()&&!p.getAbilities().invulnerable&&p.getHealth()>=8
                &&l.dimension().equals(Level.OVERWORLD)&&l.getDifficulty()!=Difficulty.PEACEFUL
                &&StoryConfig.ENCOUNTERS.get()&&StoryConfig.LISTENER.get()
                &&StoryStorage.available(p.getServer())&&!SceneRecovery.busy(p)
                &&l.canSeeSky(p.blockPosition().above())
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),
                    m->m!=self&&(m.getTarget()==p||m instanceof Listener)).isEmpty()
                &&l.getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    public static boolean loaded(ServerLevel l,BlockPos p){
        return l.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;
    }
    /** Bound explicit chunk checks before a ray or path request. Never request a missing chunk. */
    public static boolean loadedCorridor(ServerLevel l,BlockPos a,BlockPos b){
        if(a.distSqr(b)>32*32)return false;
        for(int x=(Math.min(a.getX(),b.getX())-1)>>4;x<=(Math.max(a.getX(),b.getX())+1)>>4;x++)
            for(int z=(Math.min(a.getZ(),b.getZ())-1)>>4;z<=(Math.max(a.getZ(),b.getZ())+1)>>4;z++)
                if(l.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    public static boolean safeGround(ServerLevel l,BlockPos p){
        return !l.isOutsideBuildHeight(p.below())&&!l.isOutsideBuildHeight(p.above())
                &&loaded(l,p)&&loaded(l,p.below())
                &&l.getBlockState(p.below()).isCollisionShapeFullBlock(l,p.below())
                &&!l.getBlockState(p.below()).is(Blocks.MAGMA_BLOCK)
                &&!l.getBlockState(p.below()).is(Blocks.CAMPFIRE)
                &&!l.getBlockState(p.below()).is(Blocks.SOUL_CAMPFIRE)
                &&l.getBlockState(p).isAir()&&l.getBlockState(p.above()).isAir()
                &&l.getFluidState(p).isEmpty()&&l.getFluidState(p.above()).isEmpty()
                &&l.getFluidState(p.below()).isEmpty();
    }
    public static boolean safeFootprint(ServerLevel l,BlockPos p){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            if(!safeGround(l,p.offset(x,0,z)))return false;
        return true;
    }
    public static boolean offer(ServerPlayer p,ItemStack book){
        if(!EncounterCoordinator.mayOffer(p)||(RailSurveyKit.lampObservations(book)&12)!=12||ShelterNotebook.compared(book)
                ||ShelterNotebook.horizonRecorded(book)||!eligible(p,null)
                ||!HorizonEvents.outsideFacilities(p))return false;
        var l=p.serverLevel();
        long now=l.getGameTime(),last=LAST.getOrDefault(p,-1L);
        if(last>=0&&(now<last||now-last<ListenerLogic.COOLDOWN))return false;
        if(l.getBrightness(LightLayer.SKY,p.blockPosition())<12
                ||l.getDayTime()%24000<13000||l.getDayTime()%24000>23000)return false;
        // One front-facing candidate per direction offset. No block or chunk writes.
        var origin=p.blockPosition();
        var front=p.getDirection();
        for(int side:new int[]{0,-3,3}){
            var pos=origin.relative(front,10).relative(front.getClockWise(),side);
            for(int dy:new int[]{0,1,-1}){
                var at=pos.offset(0,dy,0);
                if(!safeFootprint(l,at)||!l.canSeeSky(at.above())||!loadedCorridor(l,origin,at))continue;
                var mob=WhileAway.LISTENER.get().create(l);
                if(mob==null)return false;
                mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,p.getYRot()+180,0);
                if(!l.noCollision(mob)||!l.isUnobstructed(mob)
                        ||!l.getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox()).isEmpty()
                        ||!mob.hasLineOfSight(p))continue;
                mob.bind(p,origin);
                if(!l.addFreshEntity(mob))continue;
                if(!EncounterCoordinator.reserve(p,Kind.LISTENER)){mob.discard();return false;}
                LAST.put(p,now);
                StoryEvents.sound(p,WhileAway.LISTENER_CALL.get(),SoundSource.HOSTILE,at,.75f);
                var warning=Component.translatable("story.whileaway.listener.warning");
                p.displayClientMessage(warning,false);p.displayClientMessage(warning,true);
                return true;
            }
        }
        return false;
    }
}
