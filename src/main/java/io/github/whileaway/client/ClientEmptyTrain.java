package io.github.whileaway.client;

import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.EmptyTrainPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.CollapseGeometry;
import io.github.whileaway.core.CollapseReturnLogic;
import io.github.whileaway.core.EmptyTrainLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Render layered carriage shells and recessed windows. No world writes. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientEmptyTrain {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static long token=-1;
    private static void clear(){world=null;origin=null;age=0;token=-1;}
    public static void receive(EmptyTrainPayload packet){
        if(!packet.active()){
            if(origin!=null&&origin.equals(packet.origin())&&turns==packet.turns()&&token==packet.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||packet.turns()<0||packet.turns()>3||packet.token()<0
                ||!ClientConfig.EMPTY_TRAIN_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=packet.origin();turns=packet.turns();token=packet.token();age=0;
        if(!eligible(mc)||!volumeClear())clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&origin!=null&&mc.player!=null
                &&world.dimension().equals(Level.OVERWORLD)&&mc.player.isAlive()
                &&!mc.player.isCreative()&&!mc.player.isSpectator()&&!mc.player.isSleeping()
                &&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.EMPTY_TRAIN_SPATIAL_EFFECTS.get()
                &&CollapseReturnLogic.near(origin.distSqr(mc.player.blockPosition()))
                &&world.hasChunkAt(mc.player.blockPosition())&&world.canSeeSky(mc.player.blockPosition().above());
    }
    private static boolean volumeClear(){return CollapseGeometry.clear(world,origin,turns,world::hasChunkAt);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=EmptyTrainLogic.VISIBLE
                ||(age%10==0&&!volumeClear())))clear();
    }
    private static void part(Minecraft mc,PoseStack p,MultiBufferSource b,Block block,
            double x,double y,double z,float w,float h,float d){
        p.pushPose();
        try{
            p.translate(x,y,z);p.scale(w,h,d);
            mc.getBlockRenderer().renderSingleBlock(block.defaultBlockState(),p,b,LightTexture.pack(6,6),OverlayTexture.NO_OVERLAY);
        }finally{p.popPose();}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var p=e.getPoseStack();if(p==null)return;
        var camera=e.getCamera().getPosition();var b=mc.renderBuffers().bufferSource();
        p.pushPose();
        try{
            p.translate(origin.getX()+.5-camera.x,origin.getY()-camera.y,origin.getZ()+.5-camera.z);
            p.mulPose(Axis.YP.rotationDegrees(-90f*turns));
            for(int i=0;i<EmptyTrainLogic.CARS;i++){
                if(!EmptyTrainLogic.visible(age,i))continue;
                double x=EmptyTrainLogic.x(age,i),y=EmptyTrainLogic.BASE_Y,z=EmptyTrainLogic.FRONT_Z;
                part(mc,p,b,Blocks.DEEPSLATE_TILES,x,y,z-2,7,.7f,4);
                part(mc,p,b,Blocks.POLISHED_BLACKSTONE,x+.3,y+.7,z-1.7,6.4f,.8f,3.4f);
                part(mc,p,b,Blocks.OXIDIZED_COPPER,x,y+1.5,z-2,7,.7f,4);
                part(mc,p,b,Blocks.BLACK_CONCRETE,x+.35,y+2.2,z-1.65,6.3f,1.7f,3.3f);
                for(double edge:new double[]{-2,1.6}){
                    for(int post=0;post<4;post++)
                        part(mc,p,b,Blocks.WEATHERED_COPPER,x+.2+post*2,y+2.2,z+edge,.4f,1.7f,.4f);
                    part(mc,p,b,Blocks.CUT_COPPER,x,y+3.9,z+edge,7,.3f,.4f);
                }
                part(mc,p,b,Blocks.DEEPSLATE_TILES,x,y+4.2,z-2,7,.5f,4);
                part(mc,p,b,Blocks.DEEPSLATE_BRICKS,x+.25,y+4.7,z-1.4,6.5f,.35f,2.8f);
                for(double wheel:new double[]{1,5})
                    for(double edge:new double[]{-1.8,1.05})
                        part(mc,p,b,Blocks.POLISHED_BLACKSTONE,x+wheel,y-.65,z+edge,1.1f,.8f,.75f);
                if(i==2){
                    part(mc,p,b,Blocks.IRON_BLOCK,x+6.7,y+1.5,z-1.5,.3f,2.7f,3);
                    part(mc,p,b,Blocks.REDSTONE_BLOCK,x+6.85,y+2.4,z-.25,.15f,.5f,.5f);
                }
            }
        }finally{p.popPose();}
        b.endBatch();
    }
}
