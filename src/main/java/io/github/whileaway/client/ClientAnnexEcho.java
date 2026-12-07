package io.github.whileaway.client;

import io.github.whileaway.*;
import io.github.whileaway.content.AnnexObservation;
import io.github.whileaway.core.AnnexParadoxLogic;
import io.github.whileaway.core.AnnexParadoxLogic.Gaze;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Client-only silhouette. It has no entity, collision, attack or world mutation. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientAnnexEcho {
    private static ClientLevel world;
    private static AnnexObservation.Site site;
    private static AnnexParadoxLogic.State state;
    private static void clear(){world=null;site=null;state=null;}
    public static void receive(AnnexEchoPayload payload){
        var mc=Minecraft.getInstance();
        if(world!=null || payload.turns()<0 || payload.turns()>3 || mc.level==null
                ||mc.player==null||!ClientConfig.ANNEX_SPATIAL_EFFECTS.get())return;
        world=mc.level;
        site=new AnnexObservation.Site(payload.origin(),payload.turns());
        state=AnnexParadoxLogic.initial();
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||mc.level!=world||site==null||mc.player==null
                ||!world.dimension().equals(Level.OVERWORLD)||!mc.player.isAlive()
                ||mc.player.isCreative()||mc.player.isSpectator()||mc.player.isSleeping()
                ||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!mc.options.getCameraType().isFirstPerson()
                ||!ClientConfig.ANNEX_SPATIAL_EFFECTS.get()||!site.inCorridor(mc.player.blockPosition()))return false;
        for(int booth=0;booth<2;booth++){
            var base=site.figureBase(booth);
            for(int y=0;y<3;y++){
                var p=base.above(y);
                if(!world.hasChunkAt(p)||!world.getBlockState(p).isAir())return false;
            }
            if(!world.hasChunkAt(base.below())||!world.getBlockState(base.below()).isCollisionShapeFullBlock(world,base.below()))return false;
            for(int z=5;z<=9;z++)for(int y=2;y<=3;y++){
                var p=site.at(booth==0?4:8,y,z);
                if(!world.hasChunkAt(p)||!world.getBlockState(p).is(Blocks.GLASS))return false;
            }
        }
        return true;
    }
    private static Gaze gaze(Minecraft mc){
        var eye=mc.player.getEyePosition();
        var look=mc.player.getLookAngle();
        boolean forward=false;
        for(int booth=0;booth<2;booth++){
            var base=site.figureBase(booth);
            var target=new Vec3(base.getX()+.5,base.getY()+1.55,base.getZ()+.5);
            var delta=target.subtract(eye);
            if(delta.lengthSqr()<.01)return Gaze.BLOCKED;
            double alignment=look.dot(delta.normalize());
            if(alignment>=0)forward=true;
            if(alignment<.75)continue;
            var hit=world.clip(new ClipContext(eye,target,ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,mc.player));
            if(hit.getType()!=HitResult.Type.BLOCK||!site.window(hit.getBlockPos(),booth))
                return Gaze.BLOCKED;
            return booth==0?Gaze.LEFT:Gaze.RIGHT;
        }
        // A peripheral forward-hemisphere target is not a deliberate look-away.
        return forward?Gaze.BLOCKED:Gaze.NEITHER;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(world==null)return;
        var mc=Minecraft.getInstance();
        if(!eligible(mc)){clear();return;}
        state=AnnexParadoxLogic.tick(state,true,gaze(mc));
        if(AnnexParadoxLogic.booth(state)<0)clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES||world==null)return;
        var mc=Minecraft.getInstance();
        if(!eligible(mc)){clear();return;}
        int booth=AnnexParadoxLogic.booth(state);
        if(booth<0)return;
        var pose=event.getPoseStack();
        if(pose==null)return;
        var camera=event.getCamera().getPosition();
        BlockPos base=site.figureBase(booth);
        var buffers=mc.renderBuffers().bufferSource();
        // Narrow, stationary head and torso. No animated attack or actor identity.
        double[][] parts={{.31,0,.31,.38,1.25,.38},{.18,1.05,.18,.64,.64,.64},
                {.29,1.69,.29,.42,.48,.42}};
        for(var part:parts){
            pose.pushPose();
            try{
                pose.translate(base.getX()+part[0]-camera.x,base.getY()+part[1]-camera.y,
                        base.getZ()+part[2]-camera.z);
                pose.scale((float)part[3],(float)part[4],(float)part[5]);
                mc.getBlockRenderer().renderSingleBlock(Blocks.BLACK_CONCRETE.defaultBlockState(),
                        pose,buffers,LightTexture.pack(5,5),OverlayTexture.NO_OVERLAY);
            }finally{pose.popPose();}
        }
        buffers.endBatch();
    }
}
