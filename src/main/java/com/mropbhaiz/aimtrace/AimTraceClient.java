package com.mropbhaiz.aimtrace;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Client-only entrypoint. No networking, no packets, no server component:
 * the server cannot see this mod, it only changes what is drawn on YOUR screen.
 */
public class AimTraceClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		AimConfig.get();

		WorldRenderEvents.AFTER_ENTITIES.register(TrajectoryRenderer::render);

		// /aimtrace          -> settings screen
		// /aimtrace toggle   -> on/off
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("aimtrace")
						.executes(ctx -> {
							Minecraft mc = Minecraft.getInstance();
							mc.execute(() -> mc.setScreen(new AimConfigScreen(null)));
							return 1;
						})
						.then(ClientCommandManager.literal("toggle").executes(ctx -> {
							AimConfig c = AimConfig.get();
							c.enabled = !c.enabled;
							c.save();
							ctx.getSource().sendFeedback(Component.literal("AimTrace: " + (c.enabled ? "ON" : "OFF")));
							return 1;
						}))));
	}
}
