package com.example.angelporcelainfly.network;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record PhotonOrbSyncPayload(
        List<ChargingOrbEntry> chargingOrbs,
        List<FlyingOrbEntry> flyingOrbs
) implements CustomPacketPayload {

    public record ChargingOrbEntry(
            UUID ownerId,
            double x,
            double y,
            double z,
            float radius,
            float chargeProgress,
            boolean sevenAngelMode,
            List<Vec3> angelAnchors
    ) {}

    public record FlyingOrbEntry(
            int orbId,
            double x,
            double y,
            double z,
            float radius,
            boolean sevenAngelMode,
            boolean terminalHoming,
            List<Vec3> trailPoints
    ) {}

    public static final Type<PhotonOrbSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "photon_orb_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhotonOrbSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, msg) -> {
                        buf.writeVarInt(msg.chargingOrbs.size());
                        for (ChargingOrbEntry c : msg.chargingOrbs) {
                            buf.writeUUID(c.ownerId);
                            buf.writeDouble(c.x);
                            buf.writeDouble(c.y);
                            buf.writeDouble(c.z);
                            buf.writeFloat(c.radius);
                            buf.writeFloat(c.chargeProgress);
                            buf.writeBoolean(c.sevenAngelMode);
                            buf.writeVarInt(c.angelAnchors.size());
                            for (Vec3 anchor : c.angelAnchors) {
                                buf.writeDouble(anchor.x);
                                buf.writeDouble(anchor.y);
                                buf.writeDouble(anchor.z);
                            }
                        }

                        buf.writeVarInt(msg.flyingOrbs.size());
                        for (FlyingOrbEntry o : msg.flyingOrbs) {
                            buf.writeVarInt(o.orbId);
                            buf.writeDouble(o.x);
                            buf.writeDouble(o.y);
                            buf.writeDouble(o.z);
                            buf.writeFloat(o.radius);
                            buf.writeBoolean(o.sevenAngelMode);
                            buf.writeBoolean(o.terminalHoming);
                            buf.writeVarInt(o.trailPoints.size());
                            for (Vec3 pt : o.trailPoints) {
                                buf.writeDouble(pt.x);
                                buf.writeDouble(pt.y);
                                buf.writeDouble(pt.z);
                            }
                        }
                    },
                    buf -> {
                        int cCount = buf.readVarInt();
                        List<ChargingOrbEntry> charging = new ArrayList<>(cCount);
                        for (int i = 0; i < cCount; i++) {
                            UUID ownerId = buf.readUUID();
                            double x = buf.readDouble();
                            double y = buf.readDouble();
                            double z = buf.readDouble();
                            float radius = buf.readFloat();
                            float progress = buf.readFloat();
                            boolean sevenMode = buf.readBoolean();
                            int anchorCount = buf.readVarInt();
                            List<Vec3> anchors = new ArrayList<>(anchorCount);
                            for (int a = 0; a < anchorCount; a++) {
                                anchors.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                            }
                            charging.add(new ChargingOrbEntry(ownerId, x, y, z, radius, progress, sevenMode, anchors));
                        }

                        int fCount = buf.readVarInt();
                        List<FlyingOrbEntry> flying = new ArrayList<>(fCount);
                        for (int i = 0; i < fCount; i++) {
                            int orbId = buf.readVarInt();
                            double x = buf.readDouble();
                            double y = buf.readDouble();
                            double z = buf.readDouble();
                            float radius = buf.readFloat();
                            boolean sevenMode = buf.readBoolean();
                            boolean homing = buf.readBoolean();
                            int tCount = buf.readVarInt();
                            List<Vec3> trail = new ArrayList<>(tCount);
                            for (int t = 0; t < tCount; t++) {
                                trail.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
                            }
                            flying.add(new FlyingOrbEntry(orbId, x, y, z, radius, sevenMode, homing, trail));
                        }

                        return new PhotonOrbSyncPayload(charging, flying);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
