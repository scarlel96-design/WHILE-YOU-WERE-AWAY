package io.github.whileaway.client;

import com.mojang.math.Axis;
import io.github.whileaway.ClientConfig;
import io.github.whileaway.CollapsePayload;
import io.github.whileaway.CollapseReturnPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.CollapseGeometry;
import io.github.whileaway.core.CollapseLogic;
import io.github.whileaway.core.CollapseReturnLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Seven independently falling platform bays. No collision or forced camera. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientCollapseEvent {
    private static ClientLevel world;
    private static BlockPos origin;
    private static int turns,age;
    private static boolean returning;
    private static void clear(){world=null;origin=null;age=0;returning=false;}
    public static void receive(CollapsePayload p){
        if(!p.active()){
            if(!returning&&origin!=null&&origin.equals(p.origin())&&turns==p.turns())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||p.turns()<0||p.turns()>3
                ||!ClientConfig.COLLAPSE_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=p.origin();turns=p.turns();age=0;returning=false;
        if(!eligible(mc)||!volumeClear())clear();
    }
    public static void receiveReturn(CollapseReturnPayload p){
        if(!p.active()){
            if(returning&&origin!=null&&origin.equals(p.origin())&&turns==p.turns())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||p.turns()<0||p.turns()>3
                ||!ClientConfig.COLLAPSE_SPATIAL_EFFECTS.get())return;
        world=mc.level;origin=p.origin();turns=p.turns();age=0;returning=true;
        if(!eligible(mc)||!volumeClear())clear();
    }
    private static boolean eligible(Minecraft mc){
        return world!=null&&world==mc.level&&origin!=null&&mc.player!=null
                &&world.dimension().equals(Level.OVERWORLD)&&mc.player.isAlive()
                &&!mc.player.isCreative()&&!mc.player.isSpectator()&&!mc.player.isSleeping()
                &&mc.screen==null&&!mc.isPaused()&&!ClientScene.active()
                &&ClientConfig.COLLAPSE_SPATIAL_EFFECTS.get()
                &&(returning?CollapseReturnLogic.near(origin.distSqr(mc.player.blockPosition())):CollapseGeometry.within(origin,mc.player.blockPosition()))
                &&world.hasChunkAt(mc.player.blockPosition())
                &&world.canSeeSky(mc.player.blockPosition().above());
    }
    private static boolean volumeClear(){return CollapseGeometry.clear(world,origin,turns,world::hasChunkAt);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=(returning?CollapseReturnLogic.VISIBLE:CollapseLogic.ACTIVE)
                ||(age%10==0&&!volumeClear())))clear();
    }
    private static void part(Minecraft mc,PoseStack p,MultiBufferSource b,BlockState s,
            double x,double y,double z,float w,float h,float d){
        p.pushPose();
        try{
            p.translate(x,y,z);p.scale(w,h,d);
            mc.getBlockRenderer().renderSingleBlock(s,p,b,LightTexture.pack(7,7),OverlayTexture.NO_OVERLAY);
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
            for(int i=0;i<CollapseLogic.SECTIONS;i++){
                if(returning?!CollapseReturnLogic.fragmentVisible(age,i):!CollapseLogic.visible(age,i))continue;
                double x=-24.5+7*i,y=returning?CollapseLogic.MIN_Y+CollapseReturnLogic.fragmentRise(age,i):CollapseLogic.BASE-CollapseLogic.drop(age,i),z=CollapseLogic.DISTANCE;
                if(returning){
                    // Three broken deck fragments only. No complete facility or collision.
                    part(mc,p,b,Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState(),x+.5,y,z-2,5,1.1f,4);
                    part(mc,p,b,Blocks.IRON_BLOCK.defaultBlockState(),x+.7,y+1.1,z+.6,4,.12f,.16f);
                    part(mc,p,b,Blocks.WEATHERED_COPPER.defaultBlockState(),x+2.1,y+1.1,z-1,.6f,2,.6f);
                    continue;
                }
                part(mc,p,b,Blocks.DEEPSLATE_BRICKS.defaultBlockState(),x,y,z-5,7,1,10);
                part(mc,p,b,Blocks.STONE_BRICKS.defaultBlockState(),x,y+1,z-4.8,7,.5f,3);
                for(double rail:new double[]{1.5,3.1})
                    part(mc,p,b,Blocks.IRON_BLOCK.defaultBlockState(),x,y+1.05,z+rail,7,.12f,.16f);
                for(double edge:new double[]{-4.7,4.2}){
                    part(mc,p,b,Blocks.POLISHED_DEEPSLATE.defaultBlockState(),x+.15,y+1,z+edge,.65f,7,.65f);
                    part(mc,p,b,Blocks.POLISHED_DEEPSLATE.defaultBlockState(),x+6.2,y+1,z+edge,.65f,7,.65f);
                    part(mc,p,b,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState(),x,y+7.6,z+edge,7,.65f,.65f);
                    part(mc,p,b,Blocks.WEATHERED_COPPER.defaultBlockState(),x,y+8.2,z+edge,7,.45f,.7f);
                }
                part(mc,p,b,Blocks.DEEPSLATE_TILES.defaultBlockState(),x,y+8.5,z-5,7,.6f,10);
                part(mc,p,b,Blocks.DEEPSLATE_TILES.defaultBlockState(),x+.1,y+9.1,z-3.4,6.8f,.6f,6.8f);
                part(mc,p,b,Blocks.DEEPSLATE_TILES.defaultBlockState(),x+.1,y+9.7,z-1.5,6.8f,.6f,3);
                part(mc,p,b,Blocks.SEA_LANTERN.defaultBlockState(),x+3.2,y+7.1,z-2.8,.6f,.4f,.6f);
                if(i%2==0)part(mc,p,b,Blocks.IRON_BARS.defaultBlockState(),x+.7,y+1.5,z-4.5,5.6f,.9f,.3f);
            }
        }finally{p.popPose();}
        b.endBatch();
    }
}
