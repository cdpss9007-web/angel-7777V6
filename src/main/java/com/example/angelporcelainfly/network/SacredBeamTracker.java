package com.example.angelporcelainfly.network;

import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 客戶端神聖光束視覺紀錄器（無客戶端渲染類依賴，確保伺服器端安全載入）。
 */
public class SacredBeamTracker {

    public static final class BeamInstance {
        public final Vec3 start;
        public final Vec3 end;
        public final boolean photonBloom;
        public final long createdAtMs;
        public final long durationMs;

        public BeamInstance(Vec3 start, Vec3 end, boolean photonBloom, long createdAtMs, long durationMs) {
            this.start = start;
            this.end = end;
            this.photonBloom = photonBloom;
            this.createdAtMs = createdAtMs;
            this.durationMs = durationMs;
        }
    }

    private static final List<BeamInstance> ACTIVE_BEAMS = new CopyOnWriteArrayList<>();

    public static void addBeam(double sx, double sy, double sz, double ex, double ey, double ez, boolean photonBloom) {
        ACTIVE_BEAMS.add(new BeamInstance(
                new Vec3(sx, sy, sz),
                new Vec3(ex, ey, ez),
                photonBloom,
                System.currentTimeMillis(),
                photonBloom ? 580L : 480L
        ));
    }

    public static List<BeamInstance> getActiveBeams() {
        long now = System.currentTimeMillis();
        Iterator<BeamInstance> it = ACTIVE_BEAMS.iterator();
        while (it.hasNext()) {
            BeamInstance b = it.next();
            if (now - b.createdAtMs > b.durationMs) {
                ACTIVE_BEAMS.remove(b);
            }
        }
        return ACTIVE_BEAMS;
    }
}
