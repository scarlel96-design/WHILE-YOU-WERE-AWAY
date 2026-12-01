package io.github.whileaway.entity;

import io.github.whileaway.*;
import io.github.whileaway.core.FoldedFigureLogic;
import io.github.whileaway.core.FoldedFigureLogic.*;
import io.github.whileaway.core.HallPressureLogic;
import java.util.UUID;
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
    private int age;
    public FoldedFigure(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,16)
                .add(Attributes.MOVEMENT_SPEED,.26).add(Attributes.ATTACK_DAMAGE,3)
                .add(Attributes.FOLLOW_RANGE,12);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(POSE,0);}
    @Override protected void registerGoals(){} // No autonomous targeting, block breaking, or door goals.
    @Override public boolean canBeLeashed(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return true;}
    public void bind(UUID owner,HallEchoEvents.Site hall){witness=owner;site=hall;}
    public boolean bound(){return witness!=null && site!=null;}

    private boolean eligible(ServerLevel level,ServerPlayer p){
        return p!=null && p.level()==level && p.isAlive() && !p.isCreative() && !p.isSpectator()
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
        super.tick();
        if(!(level() instanceof ServerLevel level))return;
        if(!bound()){discard();return;}
        var player=level.getServer().getPlayerList().getPlayer(witness);
        if(!eligible(level,player)){discard();return;}
        var zone=HallEchoEvents.zone(site,player.blockPosition());
        if(zone==io.github.whileaway.core.HallEchoLogic.Zone.OUTSIDE
                || zone==io.github.whileaway.core.HallEchoLogic.Zone.END_A
                || zone==io.github.whileaway.core.HallEchoLogic.Zone.END_B
                || !withinCenter() || (age%10==0&&!intact(level))){discard();return;}
        age++;
        boolean visible=hasLineOfSight(player);
        boolean inside=HallEchoEvents.pressureZone(site,player.blockPosition());
        boolean reach=distanceToSqr(player)<=4.0;
        var result=FoldedFigureLogic.step(state,age,true,inside,visible,reach);
        state=result.state(); // Consume state before damage callback.
        entityData.set(POSE,state.phase().ordinal());
        if(state.phase()==Phase.APPROACH){
            getLookControl().setLookAt(player);
            if(age%5==0)getNavigation().moveTo(player,1.0);
        }else{
            getNavigation().stop();
            if(state.phase()!=Phase.WAITING)getLookControl().setLookAt(player);
        }
        switch(result.cue()){
            case WARN -> {
                StoryEvents.sound(player,SoundEvents.IRON_DOOR_CLOSE,SoundSource.HOSTILE,blockPosition(),.65f);
                player.displayClientMessage(Component.translatable("story.whileaway.figure.warning"),false);
            }
            case WINDUP -> {
                StoryEvents.sound(player,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.HOSTILE,blockPosition(),.7f);
                player.displayClientMessage(Component.translatable("story.whileaway.figure.windup"),true);
            }
            case HIT -> {
                if(eligible(level,player)&&intact(level)&&inside&&reach&&hasLineOfSight(player))doHurtTarget(player);
                discard();
            }
            case END -> discard();
            case NONE -> {}
        }
    }
    private boolean withinCenter(){
        var c=site.center();var p=blockPosition();
        int a=site.longZ()?p.getX()-c.getX():p.getZ()-c.getZ();
        int l=site.longZ()?p.getZ()-c.getZ():p.getX()-c.getX();
        return Math.abs(a)<=3&&Math.abs(l)<=4&&p.getY()-c.getY()>=1&&p.getY()-c.getY()<=3;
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
