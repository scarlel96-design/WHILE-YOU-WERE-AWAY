package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.core.ListenerLogic;
import io.github.whileaway.core.ListenerLogic.*;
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
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Low quadruped. It listens for movement, then retreats after sustained quiet. */
public final class Listener extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.defineId(Listener.class,EntityDataSerializers.INT);
    private static final RawAnimation WARN=RawAnimation.begin().thenLoop("animation.listener.warning");
    private static final RawAnimation WALK=RawAnimation.begin().thenLoop("animation.listener.track");
    private static final RawAnimation STRIKE=RawAnimation.begin().thenLoop("animation.listener.windup");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private BlockPos origin;
    private Vec3 previous;
    private long born=-1;
    private State state=ListenerLogic.initial();
    public Listener(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,18)
                .add(Attributes.MOVEMENT_SPEED,.28).add(Attributes.ATTACK_DAMAGE,3)
                .add(Attributes.FOLLOW_RANGE,16);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity other){}
    public void bind(ServerPlayer player,BlockPos start){
        if(owner!=null||!(level() instanceof ServerLevel l)||player.level()!=l)
            throw new IllegalStateException("Invalid listener binding");
        owner=player.getUUID();origin=start.immutable();previous=player.position();born=l.getGameTime();
        setTarget(player);
    }
    public Phase phase(){return state.phase();}
    public boolean warningPose(){return entityData.get(POSE)==Phase.WARNING.ordinal();}
    private void finish(){getNavigation().stop();setTarget(null);discard();}
    private boolean inBounds(BlockPos p){return origin!=null&&origin.distSqr(p)<=16*16;}
    private boolean pathAllowed(ServerLevel l,Path path){
        if(path==null||!path.canReach()||path.getNodeCount()==0||path.getNodeCount()>32)return false;
        for(int i=0;i<path.getNodeCount();i++){
            var n=path.getNode(i);var p=new BlockPos(n.x,n.y,n.z);
            if(!inBounds(p)||!ListenerEvents.safeFootprint(l,p))return false;
        }
        return true;
    }
    @Override public void tick(){
        if(!(level() instanceof ServerLevel l)){super.tick();return;}
        long age=l.getGameTime()-born;
        var p=owner==null?null:l.getServer().getPlayerList().getPlayer(owner);
        if(p==null||p.level()!=l||age<0||age>=ListenerLogic.LIFE||!ListenerEvents.eligible(p,this)||!EncounterCoordinator.active(p,io.github.whileaway.core.EncounterTempo.Kind.LISTENER)
                ||!inBounds(blockPosition())||!inBounds(p.blockPosition())
                ||!ListenerEvents.loaded(l,blockPosition())||!ListenerEvents.loaded(l,p.blockPosition())
                ||!isAlive()||isRemoved()){
            finish();return;
        }
        if(age%10==0&&(!HorizonEvents.outsideFacilities(p)||!l.canSeeSky(blockPosition().above()))){finish();return;}
        var position=p.position();
        boolean quiet=p.isShiftKeyDown()&&p.onGround()&&position.distanceToSqr(previous)<=.0036;
        previous=position;
        boolean visible=hasLineOfSight(p);
        boolean reach=distanceToSqr(p)<=4;
        var result=ListenerLogic.step(state,(int)age,true,quiet,visible,reach);
        state=result.state();
        entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.END){
            if(result.cue()==Cue.HIT&&!quiet&&visible&&reach&&ListenerEvents.eligible(p,this)
                    &&EncounterCoordinator.active(p,io.github.whileaway.core.EncounterTempo.Kind.LISTENER)
                    &&HorizonEvents.outsideFacilities(p)&&l.canSeeSky(blockPosition().above()))
                doHurtTarget(p);
            if(result.cue()==Cue.EVADE)p.displayClientMessage(Component.translatable("story.whileaway.listener.evaded"),true);
            finish();return;
        }
        if(state.phase()==Phase.TRACK&&!quiet&&visible){
            getLookControl().setLookAt(p);
            if(age%5==0){
                var path=getNavigation().createPath(p,0);
                if(pathAllowed(l,path))getNavigation().moveTo(path,1.0);
                else getNavigation().stop();
            }
        }else{
            getNavigation().stop();getLookControl().setLookAt(p);
        }
        if(result.cue()==Cue.WINDUP){
            StoryEvents.sound(p,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.HOSTILE,blockPosition(),.6f);
            p.displayClientMessage(Component.translatable("story.whileaway.listener.windup"),true);
        }
        super.tick();
        if(!inBounds(blockPosition()))finish();
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<>(this,"body",3,s->s.setAndContinue(switch(entityData.get(POSE)){
            case 1 -> WALK;
            case 2 -> STRIKE;
            default -> WARN;
        })));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
