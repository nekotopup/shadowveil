package com.nekotopup.shadowveil;

public enum ShadowPhase {
	NONE(0),
	ENTERING(1),
	ACTIVE(2),
	EXITING(3);

	private final int id;

	ShadowPhase(int id) {
		this.id = id;
	}

	public int getId() {
		return this.id;
	}

	public String getTranslationKey() {
		return "shadowveil.phase." + this.name().toLowerCase(java.util.Locale.ROOT);
	}

	public static ShadowPhase fromId(int id) {
		return switch (id & 3) {
			case 1 -> ENTERING;
			case 2 -> ACTIVE;
			case 3 -> EXITING;
			default -> NONE;
		};
	}
}
