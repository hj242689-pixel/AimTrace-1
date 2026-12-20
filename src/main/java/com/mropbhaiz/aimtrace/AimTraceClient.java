package com.mropbhaiz.aimtrace;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only entrypoint. No networking, no packets, no server component:
 * the server cannot see this mod, it only changes what is drawn on YOUR screen.
 */
public class AimTraceClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		AimConfig.get();

		// Z (rebindable in Options > Controls) opens the settings menu
		KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.aimtrace.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, KeyMapping.Category.MISC));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) {
				if (mc.screen == null) {
					mc.setScreen(new AimConfigScreen(null));
				}
			}
		});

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
