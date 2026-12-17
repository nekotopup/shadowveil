package com.nekotopup.shadowveil;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * Shared constants and helpers used by both the server and the client.
 */
public final class ShadowVeilState {
	public static final float MAX_STAMINA = 100.0F;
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
	public static final double SHADOW_DEPTH = 8.0;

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

	/**
	 * @return the standing Y of the highest motion blocking block (leaves ignored) in the column
	 */
	public static double surfaceY(World world, double x, double z) {
		int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MathHelper.floor(x), MathHelper.floor(z));
		double clampedTop = Math.min((double) top, (double) world.getTopY() - 1.0);
		return Math.max((double) world.getBottomY() + 1.0, clampedTop);
	}

	/**
	 * @return the target Y while inside the shadow form, always below the starting position
	 */
	public static double shadowY(World world, double startY, double x, double z) {
		double surface = surfaceY(world, x, z);
		double target = Math.min(startY - 3.0, surface - SHADOW_DEPTH);
		double minimum = (double) world.getBottomY() + 3.0;
		return Math.max(minimum, target);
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

	/**
	 * Interpolated depth used by both sides so the owning client and the server sink in sync.
	 */
	public static double shadowTargetY(World world, double entryY, double x, double z, ShadowPhase phase, int elapsedTicks) {
		double deep = shadowY(world, entryY, x, z);
		return switch (phase) {
			case ENTERING -> MathHelper.lerp(easeOutQuad(enterProgress(elapsedTicks, ENTER_TICKS)), entryY, deep);
			case ACTIVE -> deep;
			case EXITING -> MathHelper.lerp(easeInQuad(enterProgress(elapsedTicks, EXIT_TICKS)), deep, entryY);
			default -> entryY;
		};
	}
}
