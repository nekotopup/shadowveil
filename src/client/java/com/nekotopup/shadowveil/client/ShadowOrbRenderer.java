package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.net.ShadowOrbDataPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders unabsorbed black shadow orbs as orbiting black smoke wisps at their synced positions.
 */
public final class ShadowOrbRenderer {
	private static List<ShadowOrbDataPayload.OrbPos> orbs = List.of();

	private ShadowOrbRenderer() {
	}

	public static void setOrbs(ShadowOrbDataPayload payload) {
		orbs = new ArrayList<>(payload.orbs());
	}

	public static void clear() {
		orbs = List.of();
	}

	public static void tick(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world == null || orbs.isEmpty()) {
			return;
		}
		int tick = client.player == null ? 0 : client.player.age;
		for (int i = 0; i < orbs.size(); i++) {
			ShadowOrbDataPayload.OrbPos orb = orbs.get(i);
			double angle = (tick + i * 17) * 0.22;
			double radius = 0.35;
			double px = orb.x() + Math.cos(angle) * radius;
			double pz = orb.z() + Math.sin(angle) * radius;
			double py = orb.y() + 0.55 + Math.sin(angle * 0.7) * 0.15;
			world.addParticle(ParticleTypes.SMOKE, px, py, pz, 0.0, 0.012, 0.0);
			world.addParticle(ParticleTypes.LARGE_SMOKE, orb.x(), orb.y() + 0.5, orb.z(), 0.0, 0.006, 0.0);
		}
	}
}
