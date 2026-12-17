package com.nekotopup.shadowveil;

import com.nekotopup.shadowveil.net.ShadowOrbDataPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks mob kills made while shadowed and the black shadow orbs they leave behind.
 * Orbs are synced to clients as coordinates and rendered as black shadow wisps; the player
 * absorbs them manually (V / right click shadow orb item) to gain shadow essence.
 */
public final class ShadowOrbs {
	public static final int ORB_LIFETIME = 600;
	public static final double ORB_RENDER_HEIGHT = 0.75;

	private static final Map<UUID, Orb> ORBS = new HashMap<>();
	private static boolean dirty = false;

	private ShadowOrbs() {
	}

	static final class Orb {
		double x;
		double y;
		double z;
		int age;
	}

	public static void onDeath(LivingEntity entity, DamageSource source) {
		if (entity instanceof ServerPlayerEntity) {
			return;
		}
		Entity attacker = source.getAttacker();
		if (!(attacker instanceof PlayerEntity player) || player.isSpectator() || !player.isAlive()) {
			return;
		}
		if (entity.getType() == EntityType.ARMOR_STAND) {
			return;
		}
		ServerWorld world = (ServerWorld) entity.getEntityWorld();
		spawnOrbAt(world, entity.getX(), entity.getY() + 0.6, entity.getZ());
		world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.6F, 0.5F);
		world.spawnParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 1.0, entity.getZ(), 25, 0.45, 0.6, 0.45, 0.04);
		world.spawnParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY() + 1.0, entity.getZ(), 10, 0.4, 0.5, 0.4, 0.03);
		player.sendMessage(Text.translatable("shadowveil.message.shadow_orb_spawned").formatted(Formatting.DARK_PURPLE), true);
	}

	/**
	 * Called every server tick: ages orbs, keeps them synced for rendering and removes expired ones.
	 */
	public static void tick(MinecraftServer server) {
		if (!ORBS.isEmpty()) {
			Iterator<Map.Entry<UUID, Orb>> iterator = ORBS.entrySet().iterator();
			while (iterator.hasNext()) {
				Orb orb = iterator.next().getValue();
				orb.age++;
				if (orb.age >= ORB_LIFETIME) {
					iterator.remove();
					dirty = true;
				}
			}
		}
		if (dirty || server.getTicks() % 10 == 0) {
			syncAll(server);
		}
	}

	public static void syncAll(MinecraftServer server) {
		dirty = false;
		List<ShadowOrbDataPayload.OrbPos> positions = new ArrayList<>(ORBS.size());
		for (Orb orb : ORBS.values()) {
			positions.add(new ShadowOrbDataPayload.OrbPos(orb.x, orb.y, orb.z));
		}
		ShadowOrbDataPayload payload = new ShadowOrbDataPayload(positions);
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/**
	 * Tries to absorb shadow orbs near the player. Returns the number of absorbed orbs.
	 */
	public static int tryAbsorb(ServerPlayerEntity player) {
		if (ORBS.isEmpty()) {
			return 0;
		}
		ServerWorld world = player.getServerWorld();
		double radius = ShadowSkills.getAbsorbRadius(ShadowVeilState.getSkillLevel(player, ShadowSkills.RESONANCE));
		double radiusSquared = radius * radius;
		int absorbed = 0;
		Iterator<Map.Entry<UUID, Orb>> iterator = ORBS.entrySet().iterator();
		while (iterator.hasNext()) {
			Orb orb = iterator.next().getValue();
			double dx = player.getX() - orb.x;
			double dy = player.getY() + 0.8 - orb.y;
			double dz = player.getZ() - orb.z;
			if (dx * dx + dy * dy + dz * dz > radiusSquared) {
				continue;
			}
			iterator.remove();
			absorbed++;
			dirty = true;
			world.spawnParticles(ParticleTypes.LARGE_SMOKE, orb.x, orb.y + 0.5, orb.z, 18, 0.3, 0.5, 0.3, 0.03);
			world.spawnParticles(ParticleTypes.SMOKE, orb.x, orb.y + 0.5, orb.z, 22, 0.35, 0.55, 0.35, 0.04);
			for (int step = 0; step <= 6; step++) {
				double t = step / 6.0;
				double px = orb.x + (player.getX() - orb.x) * t;
				double py = orb.y + (player.getY() + 0.8 - orb.y) * t;
				double pz = orb.z + (player.getZ() - orb.z) * t;
				world.spawnParticles(ParticleTypes.SMOKE, px, py, pz, 1, 0.05, 0.05, 0.05, 0.0);
			}
		}
		if (absorbed > 0) {
			world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8F, 0.6F);
			ShadowManager.addEssence(player, absorbed);
			player.sendMessage(Text.translatable("shadowveil.message.absorbed", absorbed, ShadowManager.getEssence(player)).formatted(Formatting.DARK_PURPLE), true);
		}
		return absorbed;
	}

	public static boolean hasOrbNear(ServerPlayerEntity player) {
		double radius = ShadowSkills.getAbsorbRadius(ShadowVeilState.getSkillLevel(player, ShadowSkills.RESONANCE));
		double radiusSquared = radius * radius;
		for (Orb orb : ORBS.values()) {
			double dx = player.getX() - orb.x;
			double dy = player.getY() + 0.8 - orb.y;
			double dz = player.getZ() - orb.z;
			if (dx * dx + dy * dy + dz * dz <= radiusSquared) {
				return true;
			}
		}
		return false;
	}

	public static void spawnOrbAt(ServerWorld world, double x, double y, double z) {
		Orb orb = new Orb();
		orb.x = x;
		orb.y = y;
		orb.z = z;
		ORBS.put(UUID.randomUUID(), orb);
		dirty = true;
		world.playSound(null, x, y, z, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.5F, 0.5F);
	}

	public static int getOrbCount() {
		return ORBS.size();
	}
}
