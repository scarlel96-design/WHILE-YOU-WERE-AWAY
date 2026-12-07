package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.core.ThicketLogic;
import io.github.whileaway.core.ThicketLogic.*;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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

/** Crouching woodland pursuer. Never saves or attacks outside its reserved window. */
public final class Thicket extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.defineId(Thicket.class,EntityDataSerializers.INT);
    private static final RawAnimation WARN=RawAnimation.begin().thenLoop("animation.thicket.warning");
    private static final RawAnimation WALK=RawAnimation.begin().thenLoop("animation.thicket.pursue");
    private static final RawAnimation STILL=RawAnimation.begin().thenLoop("animation.thicket.listen");
    private static final RawAnimation STRIKE=RawAnimation.begin().thenLoop("animation.thicket.windup");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private BlockPos origin;
    private long born=-1;
    private int lastWindupSound=-100;
    private Vec3 previous;
    private State state=ThicketLogic.initial();
    public Thicket(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,18).add(Attributes.MOVEMENT_SPEED,.29)
                .add(Attributes.ATTACK_DAMAGE,4).add(Attributes.FOLLOW_RANGE,16);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity e){}
    public void bind(ServerPlayer p,BlockPos at){
        if(owner!=null||!(level() instanceof ServerLevel l)||p.level()!=l)throw new IllegalStateException("Invalid binding");
        owner=p.getUUID();origin=at.immutable();born=l.getGameTime();previous=p.position();setTarget(p);
    }
    private boolean inside(BlockPos p){return origin!=null&&origin.distSqr(p)<=256;}
    private void finish(){getNavigation().stop();setTarget(null);discard();}
    private boolean pathAllowed(ServerLevel l,Path path){
        if(path==null||!path.canReach()||path.getNodeCount()==0||path.getNodeCount()>28)return false;
        for(int i=0;i<path.getNodeCount();i++){
            var n=path.getNode(i);var p=new BlockPos(n.x,n.y,n.z);
            if(!inside(p)||!ThicketEvents.ground(l,p)||!ListenerEvents.loadedCorridor(l,blockPosition(),p))return false;
        }
        return true;
    }
    @Override public void tick(){
        if(!(level() instanceof ServerLevel l)){super.tick();return;}
        long age=l.getGameTime()-born;
        var p=owner==null?null:l.getServer().getPlayerList().getPlayer(owner);
        if(p==null||p.level()!=l||age<0||age>=ThicketLogic.LIFE||!isAlive()||isRemoved()
                ||!inside(blockPosition())||!inside(p.blockPosition())
                ||!ListenerEvents.loadedCorridor(l,blockPosition(),p.blockPosition())
                ||!ThicketEvents.ground(l,blockPosition())||!ThicketEvents.eligible(p,this)
                ||!EncounterCoordinator.active(p,Kind.THICKET)||!HorizonEvents.outsideFacilities(p)){
            finish();return;
        }
        boolean sight=hasLineOfSight(p)&&p.hasLineOfSight(this);
        boolean quiet=p.isShiftKeyDown()&&p.onGround()&&previous!=null&&p.position().distanceToSqr(previous)<=.0256;
        previous=p.position();boolean reach=distanceToSqr(p)<=4;
        var prior=state;
        var result=ThicketLogic.step(state,(int)age,true,sight,quiet,reach);
        state=result.state();entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.END){
            if(result.cue()==Cue.HIT&&reach&&sight&&!quiet&&ThicketEvents.eligible(p,this)
                    &&EncounterCoordinator.active(p,Kind.THICKET)&&HorizonEvents.outsideFacilities(p)
                    &&hasLineOfSight(p)&&p.hasLineOfSight(this)&&distanceToSqr(p)<=4)
                doHurtTarget(p);
            if(result.cue()==Cue.EVADE){
                StoryEvents.sound(p,WhileAway.AFTERIMAGE_WITHDRAW.get(),SoundSource.HOSTILE,blockPosition(),.38f);
                p.displayClientMessage(Component.translatable("story.whileaway.thicket.evaded"),true);
                int method=ThicketLogic.escapeMethod(prior,quiet,sight);
                io.github.whileaway.content.WoodlandTrace.noteEscape(p,p.blockPosition(),method);
            }
            finish();return;
        }
        if(state.phase()==Phase.PURSUE){
            getLookControl().setLookAt(p);
            if(age%5==0){
                var path=getNavigation().createPath(p,0);
                if(pathAllowed(l,path))getNavigation().moveTo(path,1.0);
                else getNavigation().stop();
            }
        }else{
            getNavigation().stop();
            // Remove horizontal drift without suppressing gravity.
            var v=getDeltaMovement();setDeltaMovement(0,v.y,0);
            if(sight&&!quiet)getLookControl().setLookAt(p);
        }
        if(result.cue()==Cue.WINDUP){
            if(age-lastWindupSound>=24){
                StoryEvents.sound(p,WhileAway.UMBRA_WINDUP.get(),SoundSource.HOSTILE,blockPosition(),.48f);
                lastWindupSound=(int)age;
            }
            p.displayClientMessage(Component.translatable("story.whileaway.thicket.windup"),true);
        }
        var path=getNavigation().getPath();if(path!=null&&!pathAllowed(l,path))getNavigation().stop();
        super.tick();
        if(!inside(blockPosition())||!ListenerEvents.loaded(l,blockPosition()))finish();
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<>(this,"body",2,s->s.setAndContinue(switch(entityData.get(POSE)){
            case 1->WALK;case 2->STILL;case 3->STRIKE;default->WARN;
        })));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
