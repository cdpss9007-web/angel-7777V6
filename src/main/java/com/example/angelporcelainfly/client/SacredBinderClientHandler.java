package com.example.angelporcelainfly.client;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import com.example.angelporcelainfly.network.PhotonChargeActionPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 客戶端神聖束縛器左鍵集氣控制：
 * - 持握期間按住左鍵啟動並持續集氣「光子能量球」，鬆開左鍵發射（切換物品或開啟介面則取消集氣）。
 * - 持握期間徹底抑制近戰揮手動畫與方塊破壞動作，避免誤敲地形。
 */
@EventBusSubscriber(modid = AngelPorcelainFlyMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class SacredBinderClientHandler {

    private static boolean chargingLeftClick = false;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            chargingLeftClick = false;
            return;
        }

        if (mc.isPaused()) {
            return;
        }

        boolean holdingBinder = mc.player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get());
        boolean attackPressed = mc.screen == null && mc.options.keyAttack.isDown();

        if (holdingBinder && attackPressed) {
            if (!chargingLeftClick) {
                chargingLeftClick = true;
                PacketDistributor.sendToServer(new PhotonChargeActionPayload(PhotonChargeActionPayload.ACTION_START));
            }
        } else if (chargingLeftClick) {
            chargingLeftClick = false;
            if (holdingBinder && mc.screen == null) {
                PacketDistributor.sendToServer(new PhotonChargeActionPayload(PhotonChargeActionPayload.ACTION_RELEASE));
            } else {
                PacketDistributor.sendToServer(new PhotonChargeActionPayload(PhotonChargeActionPayload.ACTION_CANCEL));
            }
        }
    }

    @SubscribeEvent
    public static void onInteractionKeyTriggered(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.isAttack()
                && mc.player != null
                && mc.player.getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() != null
                && event.getEntity().getMainHandItem().is(AngelPorcelainFlyMod.SACRED_BINDER.get())) {
            event.setCanceled(true);
        }
    }
}
