package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.ExcavationPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.ExcavationObservation;
import io.github.whileaway.core.ExcavationCartLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** A workerless cart appears and moves through the verified chamber. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientExcavation {
    private static ClientLevel world;
    private static ExcavationObservation.Site site;
    private static int age;
    private ClientExcavation(){}
    private static void clear(){world=null;site=null;age=0;}
    public static void receive(ExcavationPayload packet){
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3
                ||!ClientConfig.EXCAVATION_SPATIAL_EFFECTS.get())return;
        world=mc.level;site=new ExcavationObservation.Site(packet.origin(),packet.turns());age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&site!=null&&mc.player!=null
                &&world.dimension().equals(Level.OVERWORLD)&&mc.player.isAlive()
                &&!mc.player.isCreative()&&!mc.player.isSpectator()&&!mc.player.isSleeping()
                &&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.EXCAVATION_SPATIAL_EFFECTS.get()
                &&ExcavationObservation.inside(site,mc.player.blockPosition())
                &&ExcavationObservation.intact(world,site,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=ExcavationCartLogic.LIMIT))clear();
    }
    private static void part(Minecraft mc,com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.MultiBufferSource buffers,BlockState block,
            double x,double y,double z,float w,float h,float d){
        pose.pushPose();
        try{
            pose.translate(x,y,z);pose.scale(w,h,d);
            mc.getBlockRenderer().renderSingleBlock(block,pose,buffers,
                    LightTexture.pack(5,3),OverlayTexture.NO_OVERLAY);
        }finally{pose.popPose();}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(world==null||event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();
        if(!eligible(mc)){clear();return;}
        double z=ExcavationCartLogic.along(age);
        // Never draw the cart around the observer. Cancel if they approach the cue.
        if(mc.player.blockPosition().distSqr(site.at(4,1,(int)Math.round(z)))<4){clear();return;}
        var pose=event.getPoseStack();if(pose==null)return;
        var camera=event.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        pose.pushPose();
        try{
            var o=site.origin();
            pose.translate(o.getX()+.5-camera.x,o.getY()-camera.y,o.getZ()+.5-camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90f*site.turns()));
            var body=Blocks.IRON_BLOCK.defaultBlockState();
            var wheel=Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            part(mc,pose,buffers,body,3.45,1.20,z-.72,1.10f,.18f,1.44f);
            for(double x:new double[]{3.45,4.43})part(mc,pose,buffers,body,x,1.38,z-.72,.12f,.48f,1.44f);
            for(double end:new double[]{z-.72,z+.60})part(mc,pose,buffers,body,3.57,1.38,end,.86f,.48f,.12f);
            for(double x:new double[]{3.34,4.48})for(double end:new double[]{z-.49,z+.33})
                part(mc,pose,buffers,wheel,x,1.04,end,.18f,.26f,.22f);
        }finally{pose.popPose();}
        buffers.endBatch();
    }
}
