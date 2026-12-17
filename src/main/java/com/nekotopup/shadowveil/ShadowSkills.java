package com.nekotopup.shadowveil;

import net.minecraft.util.math.MathHelper;

/**
 * Skill tree of the shadow. Each of the 3 skills has 3 levels; every level costs one shadow
 * essence point. Skill levels live in the synchronized tracked data of the player and are saved
 * to the player's NBT.
 * <ul>
 *   <li>Vitality: +25 max shadow stamina per level</li>
 *   <li>Swiftness: +12% shadow flight speed per level</li>
 *   <li>Resonance: +1.5 blocks shadow orb absorb radius per level</li>
 * </ul>
 */
public final class ShadowSkills {
	public static final int SKILL_COUNT = 3;
	public static final int MAX_LEVEL = 3;
	public static final int VITALITY = 0;
	public static final int SWIFTNESS = 1;
	public static final int RESONANCE = 2;

	public static final float STAMINA_PER_LEVEL = 25.0F;
	public static final float SPEED_PER_LEVEL = 0.12F;
	public static final double RADIUS_PER_LEVEL = 1.5;
	public static final double BASE_ABSORB_RADIUS = 2.0;

	private ShadowSkills() {
	}

	public static String getTranslationKey(int skill) {
		return switch (skill) {
			case VITALITY -> "shadowveil.skill.vitality";
			case SWIFTNESS -> "shadowveil.skill.swiftness";
			case RESONANCE -> "shadowveil.skill.resonance";
			default -> "shadowveil.skill.vitality";
		};
	}

	public static String getDescriptionKey(int skill) {
		return getTranslationKey(skill) + ".desc";
	}

	public static String getLevelTranslationKey(int level) {
		return "shadowveil.skill.level." + MathHelper.clamp(level, 0, MAX_LEVEL);
	}

	public static float getStaminaBonus(int level) {
		return MathHelper.clamp(level, 0, MAX_LEVEL) * STAMINA_PER_LEVEL;
	}

	public static float getSpeedMultiplier(int level) {
		return 1.0F + MathHelper.clamp(level, 0, MAX_LEVEL) * SPEED_PER_LEVEL;
	}

	public static double getAbsorbRadius(int level) {
		return BASE_ABSORB_RADIUS + MathHelper.clamp(level, 0, MAX_LEVEL) * RADIUS_PER_LEVEL;
	}
}
