package com.mropbhaiz.aimtrace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Settings screen: every button cycles its value. Open it with /aimtrace */
public class AimConfigScreen extends Screen {
	private final Screen parent;
	private final AimConfig cfg = AimConfig.get();

	public AimConfigScreen(Screen parent) {
		super(Component.literal("AimTrace Settings"));
		this.parent = parent;
	}

	private void add(int row, Supplier<String> label, Runnable onClick) {
		int w = 240;
		int x = this.width / 2 - w / 2;
		int y = 30 + row * 24;
		Button[] holder = new Button[1];
		holder[0] = Button.builder(Component.literal(label.get()), b -> {
			onClick.run();
			cfg.save();
			b.setMessage(Component.literal(label.get()));
		}).bounds(x, y, w, 20).build();
		this.addRenderableWidget(holder[0]);
	}

	private static String onOff(boolean v) {
		return v ? "Enabled" : "Disabled";
	}

	@Override
	protected void init() {
		int r = 0;
		add(r++, () -> "Trajectory Preview: " + onOff(cfg.enabled), () -> cfg.enabled = !cfg.enabled);
		add(r++, () -> "Block hit colour: " + AimConfig.COLOR_NAMES[cfg.blockColor],
				() -> cfg.blockColor = (cfg.blockColor + 1) % AimConfig.COLOR_NAMES.length);
		add(r++, () -> "Mob hit colour: " + AimConfig.COLOR_NAMES[cfg.mobColor],
				() -> cfg.mobColor = (cfg.mobColor + 1) % AimConfig.COLOR_NAMES.length);
		add(r++, () -> "Player hit colour: " + AimConfig.COLOR_NAMES[cfg.playerColor],
				() -> cfg.playerColor = (cfg.playerColor + 1) % AimConfig.COLOR_NAMES.length);
		add(r++, () -> "No-hit line colour: " + AimConfig.COLOR_NAMES[cfg.missColor],
				() -> cfg.missColor = (cfg.missColor + 1) % AimConfig.COLOR_NAMES.length);
		add(r++, () -> "Outline targets: " + onOff(cfg.outlineTargets), () -> cfg.outlineTargets = !cfg.outlineTargets);
		add(r++, () -> "Landing marker: " + onOff(cfg.showLandingMarker), () -> cfg.showLandingMarker = !cfg.showLandingMarker);
		add(r++, () -> "Line starts at hand: " + onOff(cfg.handLine), () -> cfg.handLine = !cfg.handLine);
		add(r++, () -> "Line height: +" + cfg.lineLiftCm + " cm", () -> cfg.lineLiftCm = cfg.lineLiftCm >= 30 ? 0 : cfg.lineLiftCm + 5);
		add(r++, () -> "Line width: " + cfg.lineWidth, () -> cfg.lineWidth = cfg.lineWidth % 5 + 1);
		add(r++, () -> "Opacity: " + cfg.opacity + "%", () -> cfg.opacity = cfg.opacity >= 100 ? 25 : cfg.opacity + 25);

		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(this.width / 2 - 100, 30 + r * 24 + 10, 200, 20).build());
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().setScreen(parent);
	}
}
