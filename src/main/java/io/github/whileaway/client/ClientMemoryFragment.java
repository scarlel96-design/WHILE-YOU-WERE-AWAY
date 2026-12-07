package io.github.whileaway.client;

import io.github.whileaway.ClientConfig;
import io.github.whileaway.MemoryFragmentPayload;
import io.github.whileaway.WhileAway;
import io.github.whileaway.content.DispatchObservation;
import io.github.whileaway.content.MemoryFragmentSpace;
import io.github.whileaway.core.MemoryFragmentLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Render the remembered iron-bar gate without setting any block or changing collision. */
@EventBusSubscriber(modid=WhileAway.ID,value=Dist.CLIENT)
public final class ClientMemoryFragment {
    private static ClientLevel world;
    private static DispatchObservation.Site site;
    private static long token=-1;
    private static int age;
    private static void clear(){world=null;site=null;token=-1;age=0;}
    public static void receive(MemoryFragmentPayload p){
        if(!p.active()){
            if(site!=null&&site.origin().equals(p.origin())&&site.turns()==p.turns()&&token==p.token())clear();
            return;
        }
        var mc=Minecraft.getInstance();
        if(world!=null||mc.level==null||mc.player==null||p.turns()<0||p.turns()>3||p.token()<0
                ||!ClientConfig.MEMORY_FRAGMENT_SPATIAL_EFFECTS.get())return;
        world=mc.level;site=new DispatchObservation.Site(p.origin(),p.turns());token=p.token();age=0;
        if(!eligible(mc))clear();
    }
    private static boolean eligible(Minecraft mc){
        if(world==null||world!=mc.level||site==null||mc.player==null||!mc.player.isAlive()
                ||!world.dimension().equals(Level.OVERWORLD)||mc.player.isCreative()||mc.player.isSpectator()
                ||mc.player.isSleeping()||mc.screen!=null||mc.isPaused()||ClientScene.active()
                ||!ClientConfig.MEMORY_FRAGMENT_SPATIAL_EFFECTS.get())return false;
        double d=MemoryFragmentSpace.center(site).distSqr(mc.player.blockPosition());
        return d>=9&&d<=36&&MemoryFragmentSpace.clear(world,site,world::hasChunkAt);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(world!=null&&(!eligible(Minecraft.getInstance())||++age>=MemoryFragmentLogic.GAP-MemoryFragmentLogic.SHOW))clear();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(world==null||e.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        var mc=Minecraft.getInstance();if(!eligible(mc)){clear();return;}
        var poses=e.getPoseStack();if(poses==null)return;
        var cam=e.getCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();
        boolean eastWest=site.turns()%2==0;
        var bars=Blocks.IRON_BARS.defaultBlockState()
                .setValue(BlockStateProperties.EAST,eastWest).setValue(BlockStateProperties.WEST,eastWest)
                .setValue(BlockStateProperties.NORTH,!eastWest).setValue(BlockStateProperties.SOUTH,!eastWest);
        for(int x=5;x<=7;x++)for(int y=1;y<=3;y++){
            var at=site.at(x,y,6);
            poses.pushPose();
            try{
                poses.translate(at.getX()-cam.x,at.getY()-cam.y,at.getZ()-cam.z);
                mc.getBlockRenderer().renderSingleBlock(bars,poses,buffers,LightTexture.pack(6,6),OverlayTexture.NO_OVERLAY);
            }finally{poses.popPose();}
        }
        buffers.endBatch();
    }
}
