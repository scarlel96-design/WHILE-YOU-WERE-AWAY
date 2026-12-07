package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.core.EncounterTempo.Kind;
import io.github.whileaway.core.UmbraLogic;
import io.github.whileaway.core.UmbraLogic.*;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Narrow upright cave entity. Lit ground is not a valid pursuit route. */
public final class Umbra extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.defineId(Umbra.class,EntityDataSerializers.INT);
    private static final RawAnimation WARN=RawAnimation.begin().thenLoop("animation.umbra.warning");
    private static final RawAnimation WALK=RawAnimation.begin().thenLoop("animation.umbra.approach");
    private static final RawAnimation STRIKE=RawAnimation.begin().thenLoop("animation.umbra.windup");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private BlockPos origin;
    private long born=-1;
    private State state=UmbraLogic.initial();
    public Umbra(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,20)
                .add(Attributes.MOVEMENT_SPEED,.25).add(Attributes.ATTACK_DAMAGE,4)
                .add(Attributes.FOLLOW_RANGE,14);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity e){}
    public void bind(ServerPlayer p,BlockPos start){
        if(owner!=null||!(level() instanceof ServerLevel l)||p.level()!=l)
            throw new IllegalStateException("Invalid umbra binding");
        owner=p.getUUID();origin=start.immutable();born=l.getGameTime();setTarget(p);
    }
    public boolean warningPose(){return entityData.get(POSE)==Phase.WARNING.ordinal();}
    private void finish(){getNavigation().stop();setTarget(null);discard();}
    private boolean inside(BlockPos p){return origin!=null&&origin.distSqr(p)<=14*14;}
    private boolean pathAllowed(ServerLevel l,Path path){
        if(path==null||!path.canReach()||path.getNodeCount()==0||path.getNodeCount()>28)return false;
        for(int i=0;i<path.getNodeCount();i++){
            var n=path.getNode(i);var p=new BlockPos(n.x,n.y,n.z);
            if(!inside(p)||!UmbraEvents.safeGround(l,p)||UmbraEvents.light(l,p)>=UmbraLogic.BRIGHT)return false;
        }
        return true;
    }
    @Override public void tick(){
        if(!(level() instanceof ServerLevel l)){super.tick();return;}
        long age=l.getGameTime()-born;
        var p=owner==null?null:l.getServer().getPlayerList().getPlayer(owner);
        if(p==null||p.level()!=l||age<0||age>=UmbraLogic.LIFE||!isAlive()||isRemoved()
                ||!UmbraEvents.eligible(p,this)||!EncounterCoordinator.active(p,Kind.UMBRA)
                ||!inside(blockPosition())||!inside(p.blockPosition())
                ||!UmbraEvents.loaded(l,blockPosition())||!UmbraEvents.loaded(l,p.blockPosition())
                ||!UmbraEvents.loadedBetween(l,blockPosition(),p.blockPosition())
                ||l.canSeeSky(blockPosition().above())){
            finish();return;
        }
        if(age%10==0&&!HorizonEvents.outsideFacilities(p)){finish();return;}
        int light=Math.max(UmbraEvents.light(l,p.blockPosition()),UmbraEvents.light(l,blockPosition()));
        boolean visible=hasLineOfSight(p),reach=distanceToSqr(p)<=4;
        var result=UmbraLogic.step(state,(int)age,true,light,visible,reach);
        state=result.state();entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.END){
            if(result.cue()==Cue.HIT&&visible&&reach&&light<UmbraLogic.BRIGHT
                    &&UmbraEvents.eligible(p,this)&&EncounterCoordinator.active(p,Kind.UMBRA)
                    &&HorizonEvents.outsideFacilities(p))doHurtTarget(p);
            if(result.cue()==Cue.ESCAPE)p.displayClientMessage(Component.translatable("story.whileaway.umbra.evaded"),true);
            finish();return;
        }
        getLookControl().setLookAt(p);
        if(state.phase()==Phase.APPROACH&&visible&&light<UmbraLogic.BRIGHT){
            if(age%5==0){
                var path=getNavigation().createPath(p,0);
                if(pathAllowed(l,path))getNavigation().moveTo(path,1.0);
                else getNavigation().stop();
            }
        }else getNavigation().stop();
        if(result.cue()==Cue.WINDUP){
            StoryEvents.sound(p,SoundEvents.STONE_BREAK,SoundSource.HOSTILE,blockPosition(),.55f);
            p.displayClientMessage(Component.translatable("story.whileaway.umbra.windup"),true);
        }
        var currentPath=getNavigation().getPath();
        if(currentPath!=null&&!pathAllowed(l,currentPath))getNavigation().stop();
        super.tick();
        if(!inside(blockPosition())||!UmbraEvents.loaded(l,blockPosition()))finish();
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<>(this,"body",3,s->s.setAndContinue(switch(entityData.get(POSE)){
            case 1 -> WALK;case 2 -> STRIKE;default -> WARN;
        })));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
