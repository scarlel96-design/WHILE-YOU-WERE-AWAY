package io.github.whileaway.client;

import io.github.whileaway.WhileAway;
import io.github.whileaway.entity.Afterimage;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@EventBusSubscriber(modid=WhileAway.ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class AfterimageRenderer extends GeoEntityRenderer<Afterimage> {
    public AfterimageRenderer(EntityRendererProvider.Context c){super(c,new Model());shadowRadius=.4f;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(WhileAway.AFTERIMAGE.get(),AfterimageRenderer::new);
    }
    private static final class Model extends GeoModel<Afterimage>{
        @Override public ResourceLocation getModelResource(Afterimage e){return WhileAway.id("geo/afterimage.geo.json");}
        @Override public ResourceLocation getTextureResource(Afterimage e){return WhileAway.id("textures/entity/afterimage.png");}
        @Override public ResourceLocation getAnimationResource(Afterimage e){return WhileAway.id("animations/afterimage.animation.json");}
    }
}
