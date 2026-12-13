package com.example.angelporcelainfly.network;

import java.util.Collections;
import java.util.List;

public class HeavenlyGateClientTracker {

    private static volatile List<HeavenlyGateSyncPayload.GateEntry> activeGates = Collections.emptyList();
    private static volatile long lastSyncMs = 0L;

    public static void update(List<HeavenlyGateSyncPayload.GateEntry> gates) {
        activeGates = gates;
        lastSyncMs = System.currentTimeMillis();
    }

    public static List<HeavenlyGateSyncPayload.GateEntry> getActiveGates() {
        if (System.currentTimeMillis() - lastSyncMs > 1200L) {
            return Collections.emptyList();
        }
        return activeGates;
    }
}
