package com.example.warpyellow;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WarpYellow implements ModInitializer {
    public static final String MOD_ID = "warpyellow";

    /** How far you can warp, in blocks. */
    public static final double MAX_DISTANCE = 96.0;
    /** Cooldown between warps, in ticks (20 ticks = 1 second). */
    public static final long COOLDOWN_TICKS = 12;

    private static final Map<UUID, Long> LAST_WARP = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(TeleportRequestPayload.TYPE, TeleportRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TeleportEffectPayload.TYPE, TeleportEffectPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(TeleportRequestPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> warp(player));
        });
    }

    private static void warp(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) return;
        ServerLevel level = (ServerLevel) player.level();

        long now = level.getGameTime();
        Long last = LAST_WARP.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) return;

        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0f).scale(MAX_DISTANCE));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));

        EntityDimensions dim = player.getDimensions(player.getPose());
        double eyeHeight = player.getEyeHeight();
        Vec3 target;
        if (hit.getType() == HitResult.Type.MISS) {
            target = end.add(0, -eyeHeight, 0);
        } else {
            Direction side = hit.getDirection();
            Vec3 p = hit.getLocation();
            switch (side) {
                case UP -> target = new Vec3(p.x, p.y + 0.01, p.z);
                case DOWN -> target = new Vec3(p.x, p.y - dim.height() - 0.01, p.z);
                default -> target = new Vec3(
                        p.x + side.getStepX() * 0.45,
                        p.y - eyeHeight,
                        p.z + side.getStepZ() * 0.45);
            }
        }

        Vec3 safe = findSafe(player, level, dim, target);
        if (safe == null) {
            player.sendSystemMessage(Component.literal("\u00a7eNo room to warp there!"), true);
            return;
        }

        Vec3 from = player.position();
        LAST_WARP.put(player.getUUID(), now);

        // departure sounds
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.6f);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.8f);

        player.connection.teleport(safe.x, safe.y, safe.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0;

        // arrival sounds
        level.playSound(null, safe.x, safe.y, safe.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.35f, 2.0f);
        level.playSound(null, safe.x, safe.y, safe.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
        level.playSound(null, safe.x, safe.y, safe.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.4f);

        // tell everyone nearby to play the visuals
        for (ServerPlayer other : level.players()) {
            boolean near = other.distanceToSqr(from) < 128 * 128 || other.distanceToSqr(safe) < 128 * 128;
            if (near) {
                ServerPlayNetworking.send(other, new TeleportEffectPayload(from, safe, other == player));
            }
        }
    }

    private static Vec3 findSafe(ServerPlayer player, ServerLevel level, EntityDimensions dim, Vec3 target) {
        double[] offsets = {0, 0.5, 1.0, 1.5, 2.0, -0.5, -1.0};
        for (double dy : offsets) {
            Vec3 c = target.add(0, dy, 0);
            if (level.noCollision(player, dim.makeBoundingBox(c))) return c;
        }
        return null;
    }
}
