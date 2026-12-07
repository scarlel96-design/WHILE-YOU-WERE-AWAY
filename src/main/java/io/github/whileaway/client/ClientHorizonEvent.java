package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.HorizonPayload;
import io.github.whileaway.HorizonTracePayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.HorizonGeometry;
import io.github.whileaway.core.HorizonEventLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Draw a moving distant railway span. No entity, collision or block placement. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientHorizonEvent {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static boolean trace,previewRendered;
    private static final boolean PREVIEW=Boolean.getBoolean("whileaway.fieldPreview");
    private static void clear(){world=null;origin=null;age=0;trace=false;previewRendered=false;}
    public static void receive(HorizonPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3
                ||!ClientConfig.HORIZON_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();age=0;trace=false;
        if(!eligible(mc)||!volumeClear())clear();
    }
    public static void receiveTrace(HorizonTracePayload packet){
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3
                ||!ClientConfig.HORIZON_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();age=0;trace=true;
        if(!eligible(mc)||!volumeClear())clear();
    }
    static int previewAge(){return PREVIEW&&world!=null?age:-1;}
    static boolean renderedForPreview(boolean expectedTrace){
        return PREVIEW&&world!=null&&trace==expectedTrace&&previewRendered;
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&origin!=null&&mc.player!=null
                &&world.dimension().equals(Level.OVERWORLD)&&mc.player.isAlive()
                &&!mc.player.isCreative()&&!mc.player.isSpectator()&&!mc.player.isSleeping()
                &&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.HORIZON_SPATIAL_EFFECTS.get()
                &&HorizonGeometry.within(origin,mc.player.blockPosition())
                &&world.hasChunkAt(mc.player.blockPosition())
                &&world.canSeeSky(mc.player.blockPosition().above());
    }
    private static boolean volumeClear(){
        return HorizonGeometry.clear(world,origin,turns,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(world==null)return;
        if(!eligible(Minecraft.getInstance())||++age>=(trace?60:HorizonEventLogic.ACTIVE)||!volumeClear())clear();
    }
    private static void part(Minecraft mc,com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.MultiBufferSource buffers,BlockState block,
            double x,double y,double z,float w,float h,float d){
        pose.pushPose();
        try{
            pose.translate(x,y,z);pose.scale(w,h,d);
            mc.getBlockRenderer().renderSingleBlock(block,pose,buffers,
                    LightTexture.pack(6,6),OverlayTexture.NO_OVERLAY);
        }finally{pose.popPose();}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(world==null||event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();
        if(!eligible(mc)){clear();return;}
        var pose=event.getPoseStack();
        if(pose==null)return;
        var camera=event.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        pose.pushPose();
        try{
            pose.translate(origin.getX()+.5-camera.x,origin.getY()-camera.y,origin.getZ()+.5-camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90f*turns));
            double z=HorizonEventLogic.DISTANCE;
            for(int segment=0;segment<8;segment++){
                if(trace&&segment!=1&&segment!=4&&segment!=6)continue;
                double x=-32+segment*8,y=HorizonGeometry.BASE_Y+(trace?0:HorizonEventLogic.lift(age,segment));
                // Each section rises on its own. The whole span occupies the certified sky volume.
                part(mc,pose,buffers,Blocks.DEEPSLATE_BRICKS.defaultBlockState(),x,y,z-2,8,1.4f,4);
                // Two visible rail strips sit inside the guarded deck.
                for(int side:new int[]{-1,1}){
                    part(mc,pose,buffers,Blocks.IRON_BLOCK.defaultBlockState(),x,y+1.4,z+side*.85-.08,8,.10f,.16f);
                    double edge=z+side*1.7-.25;
                    part(mc,pose,buffers,Blocks.POLISHED_BLACKSTONE.defaultBlockState(),x,y+1.4,edge,8,.55f,.5f);
                    part(mc,pose,buffers,Blocks.DEEPSLATE_TILES.defaultBlockState(),x+.3,y+1.4,edge,.55f,6,.5f);
                    part(mc,pose,buffers,Blocks.DEEPSLATE_TILES.defaultBlockState(),x+7.15,y+1.4,edge,.55f,6,.5f);
                    part(mc,pose,buffers,Blocks.POLISHED_BLACKSTONE.defaultBlockState(),x,y+7.4,edge,8,.65f,.5f);
                }
            }
        }finally{pose.popPose();}
        buffers.endBatch();
        if(PREVIEW)previewRendered=true;
    }
}
