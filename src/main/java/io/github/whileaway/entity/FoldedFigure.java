package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.core.FoldedFigureLogic;
import io.github.whileaway.core.FoldedFigureLogic.*;
import io.github.whileaway.core.HallPressureLogic;
import java.util.UUID;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Short-lived, non-saved hall encounter. No canonical actor identity or loot. */
public final class FoldedFigure extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Integer> POSE=SynchedEntityData.defineId(FoldedFigure.class,EntityDataSerializers.INT);
    private static final RawAnimation IDLE=RawAnimation.begin().thenLoop("animation.folded_figure.idle");
    private static final RawAnimation WARNING_POSE=RawAnimation.begin().thenLoop("animation.folded_figure.warning");
    private static final RawAnimation WALK=RawAnimation.begin().thenLoop("animation.folded_figure.walk");
    private static final RawAnimation WINDUP_POSE=RawAnimation.begin().thenLoop("animation.folded_figure.windup");
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private UUID witness;
    private HallEchoEvents.Site site;
    private State state=FoldedFigureLogic.initial();
    private long bornAt=-1, lastTick=-1;
    public FoldedFigure(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,16)
                .add(Attributes.MOVEMENT_SPEED,.26).add(Attributes.ATTACK_DAMAGE,3)
                .add(Attributes.FOLLOW_RANGE,12);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){} // No autonomous targeting, block breaking, or door goals.
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity other){} // Do not shove players into the hot floor.
    @Override public boolean removeWhenFarAway(double distance){return true;}
    public void bind(UUID owner,HallEchoEvents.Site hall){
        if(bound() || !(level() instanceof ServerLevel server)) throw new IllegalStateException("Figure already bound or not server-side");
        witness=Objects.requireNonNull(owner);
        site=Objects.requireNonNull(hall);
        bornAt=server.getGameTime();
    }
    public void endVisit(){getNavigation().stop();discard();}
    public boolean expiredAt(long now){return bornAt<0 || now<bornAt || now-bornAt>=FoldedFigureLogic.LIFE;}
    public Phase phase(){return state.phase();}
    public boolean bound(){return witness!=null && site!=null;}

    private boolean eligible(ServerLevel level,ServerPlayer p){
        return p!=null && p.level()==level && EncounterCoordinator.active(p,io.github.whileaway.core.EncounterTempo.Kind.HALL) && p.isAlive() && !p.isCreative() && !p.isSpectator()
                && !p.isSleeping() && !p.getAbilities().invulnerable && !p.isInvulnerable()
                && HallPressureLogic.healthEligible(p.getHealth()) && level.dimension().equals(Level.OVERWORLD)
                && level.getDifficulty()!=Difficulty.PEACEFUL && StoryConfig.ENCOUNTERS.get()
                && StoryConfig.HALL_FIGURE.get() && StoryStorage.available(level.getServer())
                && !SceneRecovery.busy(p) && level.getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(12),
                    m->m!=this && m.getTarget()==p).isEmpty();
    }
    private boolean intact(ServerLevel level){
        var c=site.center();
        int x=site.longZ()?7:9,z=site.longZ()?9:7;
        return site.equals(HallEchoEvents.inspect(level,new BoundingBox(c.getX()-x,c.getY(),c.getZ()-z,
                c.getX()+x,c.getY()+6,c.getZ()+z))) && HallEchoEvents.pressureBoundaryIntact(level,site);
    }
    @Override public void tick(){
        if(!(level() instanceof ServerLevel level)){super.tick();return;}
        long now=level.getGameTime();
        if(!bound() || expiredAt(now) || (lastTick>=0 && now-lastTick!=1)){
            endVisit();return;
        }
        lastTick=now;
        var player=level.getServer().getPlayerList().getPlayer(witness);
        if(!eligible(level,player) || !validVisitPosition(player)
                || !insideCenter(blockPosition()) || !intact(level)){
            endVisit();return;
        }
        super.tick();
        if(isRemoved() || !isAlive())return;
        if(!insideCenter(blockPosition())){endVisit();return;}
        advanceEncounter(player,(int)(now-bornAt),cue->notifyPlayer(player,cue));
    }

    private boolean validVisitPosition(Player player){
        var zone=HallEchoEvents.zone(site,player.blockPosition());
        return zone!=io.github.whileaway.core.HallEchoLogic.Zone.OUTSIDE
                && zone!=io.github.whileaway.core.HallEchoLogic.Zone.END_A
                && zone!=io.github.whileaway.core.HallEchoLogic.Zone.END_B;
    }

    /** Shared server behavior. The live tick additionally resolves the connected owner's eligibility. */
    Cue advanceEncounter(Player player,int age,Consumer<Cue> notify){
        if(!bound() || !witness.equals(player.getUUID()) || player.level()!=level()
                || isRemoved() || !isAlive() || !player.isAlive() || !validVisitPosition(player)
                || !(level() instanceof ServerLevel server) || !intact(server)
                || !insideCenter(blockPosition())){
            endVisit();return Cue.END;
        }
        boolean visible=hasLineOfSight(player);
        boolean inside=HallEchoEvents.pressureZone(site,player.blockPosition());
        boolean reach=distanceToSqr(player)<=4.0;
        var result=FoldedFigureLogic.step(state,age,true,inside,visible,reach);
        state=result.state(); // Consume state before damage callback.
        entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.APPROACH){
            getLookControl().setLookAt(player);
            if(age%5==0){
                var path=getNavigation().createPath(player,0);
                if(pathAllowed(path))getNavigation().moveTo(path,1.0);
                else getNavigation().stop();
            }
        }else{
            getNavigation().stop();
            if(state.phase()!=Phase.WAITING)getLookControl().setLookAt(player);
        }
        if(result.cue()!=Cue.NONE)notify.accept(result.cue());
        switch(result.cue()){
            case HIT -> {
                // Recheck geometry, owner, range and sight at the actual damage boundary.
                if(!isRemoved() && player.isAlive() && intact(server)
                        && HallEchoEvents.pressureZone(site,player.blockPosition())
                        && distanceToSqr(player)<=4.0 && hasLineOfSight(player)
                        && (!(player instanceof ServerPlayer connected) || eligible(server,connected)))
                    doHurtTarget(player);
                endVisit();
            }
            case END -> endVisit();
            default -> {}
        }
        return result.cue();
    }

    private void notifyPlayer(ServerPlayer player,Cue cue){
        switch(cue){
            case WARN -> {
                StoryEvents.sound(player,WhileAway.FIGURE_UNFOLD.get(),SoundSource.HOSTILE,blockPosition(),.65f);
                var warning=Component.translatable("story.whileaway.figure.warning");
                player.displayClientMessage(warning,false);
                player.displayClientMessage(warning,true);
            }
            case WINDUP -> {
                StoryEvents.sound(player,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.HOSTILE,blockPosition(),.7f);
                player.displayClientMessage(Component.translatable("story.whileaway.figure.windup"),true);
            }
            case END -> player.displayClientMessage(Component.translatable("story.whileaway.figure.withdraw"),true);
            default -> {}
        }
    }

    boolean insideCenter(BlockPos p){
        var c=site.center();
        int a=site.longZ()?p.getX()-c.getX():p.getZ()-c.getZ();
        int l=site.longZ()?p.getZ()-c.getZ():p.getX()-c.getX();
        return Math.abs(a)<=3&&Math.abs(l)<=4&&p.getY()-c.getY()>=1&&p.getY()-c.getY()<=3;
    }

    /** Reject incomplete paths and nodes in the bypasses or unloaded chunks. */
    boolean pathAllowed(Path path){
        if(path==null || !path.canReach() || path.getNodeCount()==0
                || !(level() instanceof ServerLevel server))return false;
        for(int i=0;i<path.getNodeCount();i++){
            var node=path.getNode(i);
            var p=new BlockPos(node.x,node.y,node.z);
            if(!insideCenter(p) || server.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)==null)
                return false;
        }
        return true;
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<>(this,"body",4,s->s.setAndContinue(switch(entityData.get(POSE)){
            case 1 -> WARNING_POSE;
            case 2 -> WALK;
            case 3 -> WINDUP_POSE;
            default -> IDLE;
        })));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
