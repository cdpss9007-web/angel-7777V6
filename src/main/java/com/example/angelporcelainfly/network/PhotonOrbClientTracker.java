package com.example.angelporcelainfly.network;

import java.util.Collections;
import java.util.List;

/**
 * 客戶端光子能量球（集氣球體與飛行導引球體 + 光子軌跡）狀態紀錄器。
 */
public class PhotonOrbClientTracker {

    private static volatile List<PhotonOrbSyncPayload.ChargingOrbEntry> chargingOrbs = Collections.emptyList();
    private static volatile List<PhotonOrbSyncPayload.FlyingOrbEntry> flyingOrbs = Collections.emptyList();
    private static volatile long lastSyncMs = 0L;

    public static void update(List<PhotonOrbSyncPayload.ChargingOrbEntry> charging,
                              List<PhotonOrbSyncPayload.FlyingOrbEntry> flying) {
        chargingOrbs = charging;
        flyingOrbs = flying;
        lastSyncMs = System.currentTimeMillis();
    }

    public static List<PhotonOrbSyncPayload.ChargingOrbEntry> getChargingOrbs() {
        if (System.currentTimeMillis() - lastSyncMs > 350L) {
            return Collections.emptyList();
        }
        return chargingOrbs;
    }

    public static List<PhotonOrbSyncPayload.FlyingOrbEntry> getFlyingOrbs() {
        if (System.currentTimeMillis() - lastSyncMs > 350L) {
            return Collections.emptyList();
        }
        return flyingOrbs;
    }
}
