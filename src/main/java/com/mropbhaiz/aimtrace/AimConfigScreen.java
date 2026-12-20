package com.mropbhaiz.aimtrace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/** Settings menu (press Z, or /aimtrace). Every button cycles its value. Two pages. */
public class AimConfigScreen extends Screen {
	private static final int PAGES = 2;
	private static int page = 0;

	private final Screen parent;
	private final AimConfig cfg = AimConfig.get();

	public AimConfigScreen(Screen parent) {
		super(Component.literal("AimTrace Settings"));
		this.parent = parent;
	}

	/** col 0 = left, col 1 = right */
	private void add(int col, int row, Supplier<String> label, Runnable onClick) {
		int w = 150;
		int x = col == 0 ? this.width / 2 - w - 5 : this.width / 2 + 5;
		int y = 28 + row * 24;
		Button b = Button.builder(Component.literal(label.get()), btn -> {
			onClick.run();
			cfg.save();
			btn.setMessage(Component.literal(label.get()));
		}).bounds(x, y, w, 20).build();
		this.addRenderableWidget(b);
	}

	private static String onOff(boolean v) {
		return v ? "ON" : "OFF";
	}

	private static int next(int idx) {
		return (idx + 1) % AimConfig.COLOR_NAMES.length;
	}

	@Override
	protected void init() {
		if (page == 0) {
			add(0, 0, () -> "Aim Preview: " + onOff(cfg.enabled), () -> cfg.enabled = !cfg.enabled);
			add(1, 0, () -> "Outline targets: " + onOff(cfg.outlineTargets), () -> cfg.outlineTargets = !cfg.outlineTargets);

			add(0, 1, () -> "Block colour: " + AimConfig.COLOR_NAMES[cfg.blockColor], () -> cfg.blockColor = next(cfg.blockColor));
			add(1, 1, () -> "Mob colour: " + AimConfig.COLOR_NAMES[cfg.mobColor], () -> cfg.mobColor = next(cfg.mobColor));

			add(0, 2, () -> "Player colour: " + AimConfig.COLOR_NAMES[cfg.playerColor], () -> cfg.playerColor = next(cfg.playerColor));
			add(1, 2, () -> "No-hit colour: " + AimConfig.COLOR_NAMES[cfg.missColor], () -> cfg.missColor = next(cfg.missColor));

			add(0, 3, () -> "Line colour: " + (cfg.lineMode == 0 ? "Follows target" : "Fixed"), () -> cfg.lineMode = 1 - cfg.lineMode);
			add(1, 3, () -> "Fixed colour: " + AimConfig.COLOR_NAMES[cfg.fixedColor], () -> cfg.fixedColor = next(cfg.fixedColor));

			add(0, 4, () -> "Line width: " + cfg.lineWidth, () -> cfg.lineWidth = cfg.lineWidth % 5 + 1);
			add(1, 4, () -> "Opacity: " + cfg.opacity + "%", () -> cfg.opacity = cfg.opacity >= 100 ? 25 : cfg.opacity + 25);

			add(0, 5, () -> "Line from hand: " + onOff(cfg.handLine), () -> cfg.handLine = !cfg.handLine);
			add(1, 5, () -> "Line height: +" + cfg.lineLiftCm + " cm", () -> cfg.lineLiftCm = cfg.lineLiftCm >= 30 ? 0 : cfg.lineLiftCm + 5);

			add(0, 6, () -> "Landing marker: " + onOff(cfg.showLandingMarker), () -> cfg.showLandingMarker = !cfg.showLandingMarker);
			add(1, 6, () -> "Reset colours", () -> cfg.resetColors());
		} else {
			add(0, 0, () -> "Bow: " + onOff(cfg.showBow), () -> cfg.showBow = !cfg.showBow);
			add(1, 0, () -> "Trident: " + onOff(cfg.showTrident), () -> cfg.showTrident = !cfg.showTrident);

			add(0, 1, () -> "Crossbow: " + onOff(cfg.showCrossbow), () -> cfg.showCrossbow = !cfg.showCrossbow);
			add(1, 1, () -> "Ender pearl: " + onOff(cfg.showPearl), () -> cfg.showPearl = !cfg.showPearl);

			add(0, 2, () -> "Snowball / Egg: " + onOff(cfg.showSnowEgg), () -> cfg.showSnowEgg = !cfg.showSnowEgg);
			add(1, 2, () -> "Potions: " + onOff(cfg.showPotion), () -> cfg.showPotion = !cfg.showPotion);

			add(0, 3, () -> "XP bottle: " + onOff(cfg.showXp), () -> cfg.showXp = !cfg.showXp);
		}

		int by = this.height - 28;
		this.addRenderableWidget(Button.builder(Component.literal("Page " + (page + 1) + "/" + PAGES + "  >"), b -> {
			page = (page + 1) % PAGES;
			this.rebuildWidgets();
		}).bounds(this.width / 2 - 155, by, 150, 20).build());
		this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
				.bounds(this.width / 2 + 5, by, 150, 20).build());
	}

	@Override
	public void onClose() {
		Minecraft.getInstance().setScreen(parent);
	}
}
