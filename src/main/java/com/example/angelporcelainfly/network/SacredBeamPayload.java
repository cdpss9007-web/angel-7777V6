package com.example.angelporcelainfly.network;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SacredBeamPayload(
        double startX, double startY, double startZ,
        double endX, double endY, double endZ,
        boolean photonBloom
) implements CustomPacketPayload {

    public static final Type<SacredBeamPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "sacred_beam"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SacredBeamPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, msg) -> {
                        buf.writeDouble(msg.startX);
                        buf.writeDouble(msg.startY);
                        buf.writeDouble(msg.startZ);
                        buf.writeDouble(msg.endX);
                        buf.writeDouble(msg.endY);
                        buf.writeDouble(msg.endZ);
                        buf.writeBoolean(msg.photonBloom);
                    },
                    buf -> new SacredBeamPayload(
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readBoolean()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
