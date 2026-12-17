package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.MorphType;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowSkills;
import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Client side mirror of the local player's shadow state.
 */
public final class ShadowClientState {
	public static float stamina = ShadowVeilState.BASE_MAX_STAMINA;
	public static float maxStamina = ShadowVeilState.BASE_MAX_STAMINA;
	public static float essence = 0.0F;
	public static boolean autoDive = true;
	public static ShadowPhase phase = ShadowPhase.NONE;
	public static int phaseTicks = 0;
	/** Y the player stood on when entering the shadow form (the shadow surface at entry). */
	public static double entryY = 0.0;
	/** Current surface step Y while shadowed. */
	public static double surfaceY = 0.0;
	/** Actual body Y when the exit started. */
	public static double exitStartY = 0.0;

	private ShadowClientState() {
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ShadowPhase current = player == null ? ShadowPhase.NONE : ShadowVeilState.getPhase(player);
		if (current != ShadowClientState.phase) {
			if (current == ShadowPhase.ENTERING && player != null) {
				ShadowClientState.entryY = player.getY();
				ShadowClientState.surfaceY = player.getY();
			}
			if (current == ShadowPhase.EXITING && player != null) {
				ShadowClientState.exitStartY = player.getY();
			}
			ShadowClientState.phase = current;
			ShadowClientState.phaseTicks = 0;
		} else if (current != ShadowPhase.NONE) {
			ShadowClientState.phaseTicks++;
		} else {
			ShadowClientState.phaseTicks = 0;
		}
	}

	public static MorphType getMorph(MinecraftClient client) {
		return client.player == null ? MorphType.NONE : ShadowVeilState.getMorph(client.player);
	}

	public static int getSkillLevel(MinecraftClient client, int skill) {
		return client.player == null ? 0 : ShadowVeilState.getSkillLevel(client.player, skill);
	}

	public static float progress(int totalTicks, float tickDelta) {
		return MathHelper.clamp((ShadowClientState.phaseTicks + tickDelta) / (float) totalTicks, 0.0F, 1.0F);
	}

	public static float getSpeedMultiplier(MinecraftClient client) {
		return ShadowSkills.getSpeedMultiplier(getSkillLevel(client, ShadowSkills.SWIFTNESS));
	}

	public static void reset() {
		stamina = ShadowVeilState.BASE_MAX_STAMINA;
		maxStamina = ShadowVeilState.BASE_MAX_STAMINA;
		essence = 0.0F;
		autoDive = true;
		phase = ShadowPhase.NONE;
		phaseTicks = 0;
		entryY = 0.0;
		surfaceY = 0.0;
		exitStartY = 0.0;
	}
}
