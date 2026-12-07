package io.github.whileaway.client;

import io.github.whileaway.WhileAway;
import io.github.whileaway.entity.Siltjaw;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid=WhileAway.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class SiltjawRenderer extends GeoEntityRenderer<Siltjaw> {
    public SiltjawRenderer(EntityRendererProvider.Context c){super(c,new Model());shadowRadius=0;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(WhileAway.SILTJAW.get(),SiltjawRenderer::new);
    }
    private static final class Model extends GeoModel<Siltjaw>{
        @Override public ResourceLocation getModelResource(Siltjaw e){return WhileAway.id("geo/siltjaw.geo.json");}
        @Override public ResourceLocation getTextureResource(Siltjaw e){return WhileAway.id("textures/entity/siltjaw.png");}
        @Override public ResourceLocation getAnimationResource(Siltjaw e){return WhileAway.id("animations/siltjaw.animation.json");}
    }
}
