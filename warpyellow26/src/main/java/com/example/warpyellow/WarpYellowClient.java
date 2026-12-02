package com.example.warpyellow;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class WarpYellowClient implements ClientModInitializer {
    private static KeyMapping warpKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(WarpYellow.MOD_ID, "main"));

        warpKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.warpyellow.teleport",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (warpKey.consumeClick()) {
                if (client.player != null && ClientPlayNetworking.canSend(TeleportRequestPayload.TYPE)) {
                    ClientPlayNetworking.send(new TeleportRequestPayload());
                }
            }
            WarpAnimation.tick(client);
        });

        ClientPlayNetworking.registerGlobalReceiver(TeleportEffectPayload.TYPE, (payload, context) -> {
            WarpAnimation.start(payload.from(), payload.to(), payload.self());
            if (payload.self()) WarpOverlay.trigger();
        });

        WarpOverlay.register();
    }
}
