package com.nekotopup.shadowveil;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/**
 * Shared constants and helpers used by both the server and the client.
 */
public final class ShadowVeilState {
	public static final float BASE_MAX_STAMINA = 100.0F;
	public static final float DIVE_COST = 25.0F;
	public static final int ENTER_TICKS = 26;
	public static final int EXIT_TICKS = 30;
	public static final int ANIM_TICKS = 20;
	public static final int SPRINT_TRIGGER_TICKS = 8;
	public static final int EXIT_COOLDOWN = 60;
	public static final int EXHAUSTED_COOLDOWN = 100;
	public static final float PASSIVE_DRAIN = 0.1F;
	public static final float SPRINT_DRAIN = 0.35F;
	public static final float REGEN_PER_TICK = 0.5F;
	/** The shadow body sits exactly this many blocks below the surface step. */
	public static final double SHADOW_DEPTH = 1.0;
	public static final float ESSENCE_PER_ORB = 1.0F;
	public static final float ESSENCE_PER_LEVEL = 1.0F;

	private ShadowVeilState() {
	}

	public static boolean isShadowed(Entity entity) {
		return entity instanceof ShadowPlayer shadowPlayer && shadowPlayer.shadowveil$getPhase() != ShadowPhase.NONE;
	}

	public static ShadowPhase getPhase(Entity entity) {
		return entity instanceof ShadowPlayer shadowPlayer ? shadowPlayer.shadowveil$getPhase() : ShadowPhase.NONE;
	}

	public static MorphType getMorph(Entity entity) {
		return entity instanceof ShadowPlayer shadowPlayer ? shadowPlayer.shadowveil$getMorph() : MorphType.NONE;
	}

	public static int getSkillLevel(Entity entity, int skill) {
		return entity instanceof ShadowPlayer shadowPlayer ? shadowPlayer.shadowveil$getSkillLevel(skill) : 0;
	}

	public static float getEssence(Entity entity) {
		return entity instanceof ShadowPlayer shadowPlayer ? shadowPlayer.shadowveil$getEssence() : 0.0F;
	}

	public static float getMaxStamina(Entity entity) {
		return BASE_MAX_STAMINA + ShadowSkills.getStaminaBonus(getSkillLevel(entity, ShadowSkills.VITALITY));
	}

	public static float getBaseMaxStamina() {
		return BASE_MAX_STAMINA;
	}

	public static float enterProgress(int elapsedTicks, int totalTicks) {
		return MathHelper.clamp((float) elapsedTicks / (float) totalTicks, 0.0F, 1.0F);
	}

	public static float easeOutQuad(float progress) {
		float remaining = 1.0F - MathHelper.clamp(progress, 0.0F, 1.0F);
		return 1.0F - remaining * remaining;
	}

	public static float easeInQuad(float progress) {
		float clamped = MathHelper.clamp(progress, 0.0F, 1.0F);
		return clamped * clamped;
	}
}
