package com.example.warpyellow;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Server -> Client: play the warp visuals. {@code self} is true for the player who warped. */
public record TeleportEffectPayload(Vec3 from, Vec3 to, boolean self) implements CustomPacketPayload {
    public static final Type<TeleportEffectPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(WarpYellow.MOD_ID, "teleport_effect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TeleportEffectPayload> CODEC = StreamCodec.ofMember(
            (value, buf) -> {
                buf.writeDouble(value.from.x); buf.writeDouble(value.from.y); buf.writeDouble(value.from.z);
                buf.writeDouble(value.to.x);   buf.writeDouble(value.to.y);   buf.writeDouble(value.to.z);
                buf.writeBoolean(value.self);
            },
            buf -> new TeleportEffectPayload(
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
                    buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
