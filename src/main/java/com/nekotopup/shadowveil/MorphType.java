package com.nekotopup.shadowveil;

import java.util.Locale;

public enum MorphType {
	NONE(0, "player", 1.0F),
	BAT(1, "bat", 1.35F),
	SPIDER(2, "spider", 0.95F),
	ENDERMAN(3, "enderman", 1.15F);

	private final int id;
	private final String key;
	private final float speedMultiplier;

	MorphType(int id, String key, float speedMultiplier) {
		this.id = id;
		this.key = key;
		this.speedMultiplier = speedMultiplier;
	}

	public int getId() {
		return this.id;
	}

	public String getTranslationKey() {
		return "shadowveil.morph." + this.key;
	}

	public float getSpeedMultiplier() {
		return this.speedMultiplier;
	}

	public MorphType next() {
		MorphType[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}

	public static MorphType fromId(int id) {
		return switch (id & 3) {
			case 1 -> BAT;
			case 2 -> SPIDER;
			case 3 -> ENDERMAN;
			default -> NONE;
		};
	}

	public static MorphType fromName(String name) {
		if (name == null) {
			return null;
		}
		String normalized = name.toLowerCase(Locale.ROOT);
		return switch (normalized) {
			case "player", "shadow", "none", "bayangan" -> NONE;
			case "bat", "kelelawar" -> BAT;
			case "spider", "laba-laba", "labalaba" -> SPIDER;
			case "enderman" -> ENDERMAN;
			default -> null;
		};
	}
}
