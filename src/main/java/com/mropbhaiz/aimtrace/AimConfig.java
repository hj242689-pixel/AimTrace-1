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

	/** Colour presets (name, 0xRRGGBB). Only append at the end, saved configs store indices. */
	public static final String[] COLOR_NAMES = {
			"Yellow", "Green", "Blue", "Red", "Orange", "Cyan", "Purple", "White", "Ice Blue",
			"Pink", "Lime", "Gold", "Teal", "Magenta", "Sky Blue", "Grey"};
	public static final int[] COLOR_VALUES = {
			0xE6D84A, 0x20F050, 0x3C6EFF, 0xE03C3C, 0xE88A1A, 0x2EC4C4, 0xA050E0, 0xE8E8E8, 0x78B4D2,
			0xF06CB4, 0x9BE04A, 0xE0B030, 0x20B2A0, 0xD040D0, 0x60C0FF, 0x9A9A9A};

	public int configVersion = 0;

	// general
	public boolean enabled = true;
	public boolean outlineTargets = true;
	public boolean showLandingMarker = true;

	// colours (indices into COLOR_NAMES)
	public int blockColor = 1;   // Green
	public int mobColor = 1;     // Green
	public int playerColor = 2;  // Blue
	public int missColor = 1;    // Green (line when nothing is hit)
	public int lineMode = 0;     // 0 = line colour follows the target, 1 = fixed colour
	public int fixedColor = 1;   // used when lineMode == 1

	// line look
	public boolean handLine = true;
	public int lineLiftCm = 10;
	public int lineWidth = 2;    // 1..5
	public int opacity = 100;    // 25, 50, 75, 100

	// which items show a preview
	public boolean showBow = true;
	public boolean showTrident = true;
	public boolean showCrossbow = true;
	public boolean showPearl = true;
	public boolean showSnowEgg = true;
	public boolean showPotion = true;
	public boolean showXp = true;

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
					c.save();
					return c;
				}
			}
		} catch (Exception e) {
			System.err.println("[AimTrace] Could not read config, using defaults: " + e);
		}
		AimConfig c = new AimConfig();
		c.configVersion = 3;
		c.save();
		return c;
	}

	/** Back to the default look: green line / block / mob, blue player. */
	public void resetColors() {
		blockColor = 1;
		mobColor = 1;
		playerColor = 2;
		missColor = 1;
		lineMode = 0;
		fixedColor = 1;
	}

	private void sanitize() {
		if (configVersion < 3) { // older config: switch to the green / blue default look
			resetColors();
			handLine = true;
			lineLiftCm = 10;
			configVersion = 3;
		}
		int n = COLOR_NAMES.length;
		blockColor = Math.floorMod(blockColor, n);
		mobColor = Math.floorMod(mobColor, n);
		playerColor = Math.floorMod(playerColor, n);
		missColor = Math.floorMod(missColor, n);
		fixedColor = Math.floorMod(fixedColor, n);
		lineMode = lineMode == 1 ? 1 : 0;
		lineLiftCm = Math.max(0, Math.min(30, lineLiftCm));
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
