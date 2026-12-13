package com.example.angelporcelainfly.client;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.client.model.AngelPorcelainFlyModel;
import com.example.angelporcelainfly.client.renderer.AngelPorcelainFlyItemRenderer;
import com.example.angelporcelainfly.client.renderer.AngelPorcelainFlyRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(
                AngelPorcelainFlyModel.LAYER_LOCATION,
                AngelPorcelainFlyModel::createBodyLayer
        );
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_FLY.get(),
                AngelPorcelainFlyRenderer::new
        );
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions statueExtensions = new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (this.renderer == null) {
                    this.renderer = new AngelPorcelainFlyItemRenderer();
                }
                return this.renderer;
            }
        };

        event.registerItem(
                statueExtensions,
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_FLY_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_HORN_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_SCROLL_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_ORB_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_SWORD_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_SHIELD_STATUE.get(),
                AngelPorcelainFlyMod.ANGEL_PORCELAIN_EMPTY_STATUE.get()
        );
    }
}
