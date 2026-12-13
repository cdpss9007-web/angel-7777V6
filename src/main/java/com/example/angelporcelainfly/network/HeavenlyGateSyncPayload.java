package com.example.angelporcelainfly.network;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * 同步啟動中的「天國天梯雲朵 + 16 格高天門」座標、朝向與剩餘進度至客戶端渲染器。
 */
public record HeavenlyGateSyncPayload(List<GateEntry> gates) implements CustomPacketPayload {

    public record GateEntry(
            double keyholeX,
            double keyholeY,
            double keyholeZ,
            double gateBaseX,
            double gateBaseY,
            double gateBaseZ,
            int dirStepX,
            int dirStepZ,
            float gateHeight,
            float remainingRatio
    ) {}

    public static final Type<HeavenlyGateSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "heavenly_gate_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HeavenlyGateSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, msg) -> {
                        buf.writeVarInt(msg.gates.size());
                        for (GateEntry g : msg.gates) {
                            buf.writeDouble(g.keyholeX);
                            buf.writeDouble(g.keyholeY);
                            buf.writeDouble(g.keyholeZ);
                            buf.writeDouble(g.gateBaseX);
                            buf.writeDouble(g.gateBaseY);
                            buf.writeDouble(g.gateBaseZ);
                            buf.writeInt(g.dirStepX);
                            buf.writeInt(g.dirStepZ);
                            buf.writeFloat(g.gateHeight);
                            buf.writeFloat(g.remainingRatio);
                        }
                    },
                    buf -> {
                        int count = buf.readVarInt();
                        List<GateEntry> list = new ArrayList<>(count);
                        for (int i = 0; i < count; i++) {
                            list.add(new GateEntry(
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readDouble(),
                                    buf.readInt(),
                                    buf.readInt(),
                                    buf.readFloat(),
                                    buf.readFloat()
                            ));
                        }
                        return new HeavenlyGateSyncPayload(list);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
