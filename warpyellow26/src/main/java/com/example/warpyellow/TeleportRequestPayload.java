package com.example.warpyellow;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client -> Server: "please warp me to where I'm looking". */
public record TeleportRequestPayload() implements CustomPacketPayload {
    public static final Type<TeleportRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(WarpYellow.MOD_ID, "teleport_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TeleportRequestPayload> CODEC =
            StreamCodec.unit(new TeleportRequestPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
