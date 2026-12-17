package com.nekotopup.shadowveil;

import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Tiny facade so items and commands call the same orb logic.
 */
public final class ShadowMechanics {
	private ShadowMechanics() {
	}

	public static int absorbNearby(ServerPlayerEntity player) {
		return ShadowOrbs.tryAbsorb(player);
	}

	public static boolean hasOrbNear(ServerPlayerEntity player) {
		return ShadowOrbs.hasOrbNear(player);
	}
}
