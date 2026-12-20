package com.mropbhaiz.aimtrace;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Simple JSON config stored in .minecraft/config/aimtrace.json */
public final class AimConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aimtrace.json");

	/** Colour presets (name, 0xRRGGBB). */
	public static final String[] COLOR_NAMES = {"Yellow", "Green", "Blue", "Red", "Orange", "Cyan", "Purple", "White", "Ice Blue"};
	public static final int[] COLOR_VALUES = {0xE6D84A, 0x38C860, 0x3C6EFF, 0xE03C3C, 0xE88A1A, 0x2EC4C4, 0xA050E0, 0xE8E8E8, 0x78B4D2};

	public int configVersion = 0;
	public boolean enabled = true;
	public boolean handLine = true;   // line visibly starts from your hand
	public int lineLiftCm = 10;       // lifts the start of the line (cm)
	public boolean outlineTargets = true;
	public boolean showLandingMarker = true;
	public int blockColor = 8;   // index -> Ice Blue
	public int mobColor = 1;     // index -> Green
	public int playerColor = 2;  // index -> Blue
	public int missColor = 8;    // index -> Ice Blue (line when nothing is hit)
	public int lineWidth = 2;    // 1..5
	public int opacity = 100;    // 25, 50, 75, 100

	private static AimConfig instance;

	public static AimConfig get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static AimConfig load() {
		try {
			if (Files.exists(FILE)) {
				AimConfig c = GSON.fromJson(Files.readString(FILE), AimConfig.class);
				if (c != null) {
					c.sanitize();
					return c;
				}
			}
		} catch (Exception e) {
			System.err.println("[AimTrace] Could not read config, using defaults: " + e);
		}
		AimConfig c = new AimConfig();
		c.configVersion = 2;
		c.save();
		return c;
	}

	private void sanitize() {
		if (configVersion < 2) { // older config: move to the new soft ice-blue look
			blockColor = 8;
			missColor = 8;
			handLine = true;
			lineLiftCm = 10;
			configVersion = 2;
		}
		lineLiftCm = Math.max(0, Math.min(30, lineLiftCm));
		blockColor = Math.floorMod(blockColor, COLOR_NAMES.length);
		mobColor = Math.floorMod(mobColor, COLOR_NAMES.length);
		playerColor = Math.floorMod(playerColor, COLOR_NAMES.length);
		missColor = Math.floorMod(missColor, COLOR_NAMES.length);
		lineWidth = Math.max(1, Math.min(5, lineWidth));
		opacity = Math.max(25, Math.min(100, opacity));
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[AimTrace] Could not save config: " + e);
		}
	}

	public int rgb(int index) {
		return COLOR_VALUES[Math.floorMod(index, COLOR_VALUES.length)];
	}
}
