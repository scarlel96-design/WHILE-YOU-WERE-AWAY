package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.content.FishingEchoSpace;
import io.github.whileaway.content.SiltjawSpace;
import io.github.whileaway.core.SiltjawLogic;
import io.github.whileaway.core.SiltjawLogic.*;
import io.github.whileaway.core.EncounterTempo.Kind;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Track-bound underwater ambusher. No land pursuit, pull, loot or persistence. */
public final class Siltjaw extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.defineId(Siltjaw.class,EntityDataSerializers.INT);
    private static final RawAnimation WARN=RawAnimation.begin().thenLoop("animation.siltjaw.warning");
    private static final RawAnimation GLIDE=RawAnimation.begin().thenLoop("animation.siltjaw.glide");
    private static final RawAnimation BITE=RawAnimation.begin().thenLoop("animation.siltjaw.windup");
    private static final RawAnimation RETREAT=RawAnimation.begin().thenLoop("animation.siltjaw.withdraw");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID owner;
    private FishingEchoSpace.Line line;
    private long born=-1;
    private double across;
    private State state=SiltjawLogic.initial();

    public Siltjaw(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;setNoGravity(true);}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,16).add(Attributes.MOVEMENT_SPEED,.11)
                .add(Attributes.ATTACK_DAMAGE,3).add(Attributes.FOLLOW_RANGE,10);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){}
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity e){}
    @Override public boolean canBreatheUnderwater(){return true;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public void travel(Vec3 input){if(level().isClientSide)super.travel(input);}
    public void bind(ServerPlayer p,FishingEchoSpace.Line at,double start){
        if(owner!=null||!(level() instanceof ServerLevel l)||p.level()!=l||at==null||!Double.isFinite(start)||Math.abs(start)>3)
            throw new IllegalStateException("Invalid binding");
        owner=p.getUUID();line=at;born=l.getGameTime();across=start;setTarget(p);
    }
    private void finish(){setTarget(null);getNavigation().stop();discard();}
    private boolean clear(ServerLevel l){
        return SiltjawSpace.clear(l,line,q->ListenerEvents.loaded(l,q));
    }
    private void face(Vec3 delta){
        if(delta.horizontalDistanceSqr()<.00001)return;
        float yaw=(float)(Math.atan2(-delta.x,delta.z)*180/Math.PI);
        setYRot(yaw);setYBodyRot(yaw);setYHeadRot(yaw);
    }
    private boolean advance(ServerLevel l,double goal){
        double next=SiltjawLogic.advance(across,goal);
        var desired=SiltjawSpace.at(line,next);var delta=desired.subtract(position());
        if(delta.lengthSqr()>.04||!l.noCollision(this,getBoundingBox().move(delta)))return false;
        face(delta);move(MoverType.SELF,delta);
        if(position().distanceToSqr(desired)>.0001)return false;
        across=next;return true;
    }
    @Override public void tick(){
        if(!(level() instanceof ServerLevel l)){super.tick();return;}
        var p=owner==null?null:l.getServer().getPlayerList().getPlayer(owner);
        long age=l.getGameTime()-born;
        if(p==null||p.level()!=l||line==null||age<0||age>=SiltjawLogic.LIFE||!isAlive()||isRemoved()
                ||position().distanceToSqr(SiltjawSpace.at(line,across))>.01
                ||!SiltjawEvents.eligible(p,this,line)||!EncounterCoordinator.active(p,Kind.SILTJAW)
                ||!ListenerEvents.loadedCorridor(l,blockPosition(),p.blockPosition())
                ||!clear(l)||(age%20==0&&!HorizonEvents.outsideFacilities(p))){finish();return;}
        boolean submerged=p.isUnderWater(),sight=hasLineOfSight(p)&&p.hasLineOfSight(this);
        boolean reach=distanceToSqr(p)<=SiltjawLogic.REACH_SQUARED;
        var result=SiltjawLogic.step(state,(int)age,true,submerged,sight,reach);
        state=result.state();entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.END){
            if(result.cue()==Cue.ESCAPE){
                StoryEvents.sound(p,WhileAway.WEATHER_HUSH.get(),SoundSource.HOSTILE,blockPosition(),.28f);
                p.displayClientMessage(Component.translatable("story.whileaway.siltjaw.evaded"),true);
            }
            finish();return;
        }
        if(result.cue()==Cue.WARN_BITE){
            face(p.position().subtract(position()));
            StoryEvents.sound(p,WhileAway.DISPATCH_REPLY.get(),SoundSource.HOSTILE,blockPosition(),.48f);
            p.displayClientMessage(Component.translatable("story.whileaway.siltjaw.windup"),true);
        }
        if(result.cue()==Cue.HIT&&p.isUnderWater()&&hasLineOfSight(p)&&p.hasLineOfSight(this)
                &&distanceToSqr(p)<=SiltjawLogic.REACH_SQUARED&&SiltjawEvents.eligible(p,this,line)
                &&EncounterCoordinator.active(p,Kind.SILTJAW)&&HorizonEvents.outsideFacilities(p)){
            p.hurt(l.damageSources().mobAttack(this),3f);
            p.displayClientMessage(Component.translatable("story.whileaway.siltjaw.withdraw"),true);
        }
        if(state.phase()==Phase.GLIDE&&sight&&!advance(l,SiltjawSpace.project(line,p.position()))){finish();return;}
        if(state.phase()==Phase.WITHDRAW&&!advance(l,SiltjawSpace.project(line,p.position())>=0?-3:3)){finish();return;}
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if(position().distanceToSqr(SiltjawSpace.at(line,across))>.01)finish();
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<>(this,"body",2,s->s.setAndContinue(switch(entityData.get(POSE)){
            case 1->GLIDE;case 2->BITE;case 3->RETREAT;default->WARN;
        })));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
