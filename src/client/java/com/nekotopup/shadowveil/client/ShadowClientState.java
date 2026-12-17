package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.MorphType;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/**
 * Client side mirror of the local player's shadow state.
 */
public final class ShadowClientState {
	public static float stamina = ShadowVeilState.MAX_STAMINA;
	public static boolean autoDive = true;
	public static ShadowPhase phase = ShadowPhase.NONE;
	public static int phaseTicks = 0;
	public static double entryY = 0.0;
	public static double exitStartY = 0.0;

	private ShadowClientState() {
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		ShadowPhase current = player == null ? ShadowPhase.NONE : ShadowVeilState.getPhase(player);
		if (current != ShadowClientState.phase) {
			if (current == ShadowPhase.ENTERING && player != null) {
				ShadowClientState.entryY = player.getY();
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

	public static float progress(int totalTicks, float tickDelta) {
		return MathHelper.clamp((ShadowClientState.phaseTicks + tickDelta) / (float) totalTicks, 0.0F, 1.0F);
	}

	public static float getFovMultiplier(float tickDelta) {
		return switch (ShadowClientState.phase) {
			case NONE -> 1.0F;
			case ACTIVE -> 0.85F;
			case ENTERING -> MathHelper.lerp(progress(ShadowVeilState.ENTER_TICKS, tickDelta), 1.0F, 0.85F);
			case EXITING -> MathHelper.lerp(progress(ShadowVeilState.EXIT_TICKS, tickDelta), 0.85F, 1.0F);
		};
	}

	public static void reset() {
		stamina = ShadowVeilState.MAX_STAMINA;
		autoDive = true;
		phase = ShadowPhase.NONE;
		phaseTicks = 0;
		entryY = 0.0;
		exitStartY = 0.0;
	}
}
