package com.example.angelporcelainfly.network;

import com.example.angelporcelainfly.AngelPorcelainFlyMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record PhotonChargeActionPayload(byte action) implements CustomPacketPayload {

    public static final byte ACTION_START = 0;
    public static final byte ACTION_RELEASE = 1;
    public static final byte ACTION_CANCEL = 2;

    public static final Type<PhotonChargeActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(AngelPorcelainFlyMod.MOD_ID, "photon_charge_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PhotonChargeActionPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, msg) -> buf.writeByte(msg.action),
                    buf -> new PhotonChargeActionPayload(buf.readByte())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
