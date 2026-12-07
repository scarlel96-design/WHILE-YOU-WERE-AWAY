package io.github.whileaway;

import io.github.whileaway.content.DispatchNotebook;
import io.github.whileaway.core.AfterimageLogic;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.entity.Afterimage;
import io.github.whileaway.entity.Wayfarer;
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
import net.neoforged.neoforge.common.ModConfigSpec;

/** Optional field encounter after archive return research. No canonical revelation. */
public final class AfterimageEvents {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    static{
        var b=new ModConfigSpec.Builder();
        ENABLED=b.comment("Allow the gaze-sensitive temporary Afterimage encounter.").define("enabled",true);
        SPEC=b.build();
    }
    private static final WeakHashMap<ServerPlayer,Long> LAST=new WeakHashMap<>();
    private AfterimageEvents(){}
    public static boolean eligible(ServerPlayer p,Afterimage self){
        var l=p.serverLevel();
        return ENABLED.get()&&EncounterCoordinator.context(p)&&p.getHealth()>=8
                &&!p.isInvulnerable()&&!p.getAbilities().invulnerable
                &&l.getDifficulty()!=Difficulty.PEACEFUL&&ListenerEvents.loaded(l,p.blockPosition())
                &&l.canSeeSky(p.blockPosition().above())
                &&l.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(16),
                    m->m!=self&&(m.getTarget()==p||m instanceof Afterimage)).isEmpty()
                &&l.getEntitiesOfClass(Wayfarer.class,p.getBoundingBox().inflate(24)).isEmpty();
    }
    public static boolean ground(ServerLevel l,BlockPos p){
        if(!ListenerEvents.safeGround(l,p)||l.isOutsideBuildHeight(p.above(2)))return false;
        return l.getBlockState(p.above(2)).isAir()&&l.getFluidState(p.above(2)).isEmpty()
                &&l.canSeeSky(p.above(2));
    }
    public static boolean offer(ServerPlayer p,ItemStack book){
        if(!EncounterCoordinator.mayOffer(p)||!eligible(p,null)||!p.onGround()||!HorizonEvents.outsideFacilities(p))return false;
        var trace=DispatchNotebook.collapseTrace(book);
        if(trace==null||!trace.examined()||trace.origin().distSqr(p.blockPosition())<48*48)return false;
        var l=p.serverLevel();long now=l.getGameTime(),last=LAST.getOrDefault(p,-1L);
        long day=Math.floorMod(l.getDayTime(),24000);
        if(day<13000||day>=23000||now<0||(last>=0&&(now<last||now-last<AfterimageLogic.COOLDOWN)))return false;
        var start=p.blockPosition();var front=p.getDirection();
        for(int side:new int[]{-2,2,0})for(int dy:new int[]{0,1,-1}){
            var at=start.relative(front,9).relative(front.getClockWise(),side).offset(0,dy,0);
            if(!ground(l,at)||!ListenerEvents.loadedCorridor(l,start,at))continue;
            var mob=WhileAway.AFTERIMAGE.get().create(l);
            if(mob==null)return false;
            mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,p.getYRot()+180,0);
            if(!l.noCollision(mob)||!l.isUnobstructed(mob)
                    ||!l.getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox()).isEmpty()||!mob.hasLineOfSight(p))continue;
            mob.bind(p,start);
            if(!l.addFreshEntity(mob))continue;
            if(!EncounterCoordinator.reserve(p,Kind.AFTERIMAGE)){mob.discard();return false;}
            LAST.put(p,now);
            StoryEvents.sound(p,WhileAway.AFTERIMAGE_WARNING.get(),SoundSource.HOSTILE,at,.5f);
            var msg=Component.translatable("story.whileaway.afterimage.warning");
            p.displayClientMessage(msg,false);p.displayClientMessage(msg,true);
            return true;
        }
        return false;
    }
    public static boolean outside(ServerPlayer p){return HorizonEvents.outsideFacilities(p);}
}
