package com.nekotopup.shadowveil;

import com.nekotopup.shadowveil.net.ShadowActionC2SPayload;
import com.nekotopup.shadowveil.net.ShadowSyncS2CPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server side brain of the mod: phases, stamina, the sprint dive and world protections.
 */
public final class ShadowManager {
	private static final Map<UUID, ServerState> STATES = new HashMap<>();

	private ShadowManager() {
	}

	static final class ServerState {
		float stamina = ShadowVeilState.MAX_STAMINA;
		boolean autoDive = true;
		int transitionTicks = 0;
		int diveCooldown = 0;
		int sprintTicks = 0;
		boolean shadowSprinting = false;
		double entryX;
		double entryY;
		double entryZ;
		double exitStartY;
		double lastX;
		double lastZ;
		boolean hasLast = false;
		int syncTicks = 0;
		boolean syncDirty = true;
	}

	static ServerState state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), id -> new ServerState());
	}

	public static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			ServerState serverState = state(player);
			ShadowPhase phase = ShadowVeilState.getPhase(player);
			if (phase != ShadowPhase.NONE) {
				keepShadowState(player);
				applyDepth(player, serverState, phase);
				if (player.age % 20 == 0) {
					clearMobTargets(player);
				}
			}
			switch (phase) {
				case ENTERING -> {
					serverState.transitionTicks--;
					if (serverState.transitionTicks <= 0) {
						serverState.transitionTicks = 0;
						setPhase(player, ShadowPhase.ACTIVE);
						ServerWorld world = player.getServerWorld();
						world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_PORTAL_TRAVEL, SoundCategory.PLAYERS, 0.5F, 0.6F);
						spawnBlackSmoke(world, player.getX(), player.getY() + 0.7, player.getZ(), 30, 0.5, 0.5, 0.5, 0.03);
					}
				}
				case EXITING -> {
					serverState.transitionTicks--;
					if (serverState.transitionTicks <= 0) {
						finishExit(player, serverState);
					}
				}
				case ACTIVE -> tickActive(player, serverState);
				case NONE -> tickNormal(player, serverState);
			}
			serverState.lastX = player.getX();
			serverState.lastZ = player.getZ();
			serverState.hasLast = true;
			serverState.syncTicks++;
			if (serverState.syncDirty || serverState.syncTicks >= 4) {
				serverState.syncTicks = 0;
				serverState.syncDirty = false;
				ServerPlayNetworking.send(player, new ShadowSyncS2CPayload(serverState.stamina, serverState.autoDive));
			}
		}
	}

	public static void setPhase(ServerPlayerEntity player, ShadowPhase phase) {
		((ShadowPlayer) player).shadowveil$setPhase(phase);
	}

	private static void keepShadowState(ServerPlayerEntity player) {
		player.noClip = true;
		player.setNoGravity(true);
		player.fallDistance = 0.0F;
		player.extinguish();
		player.setAir(player.getMaxAir());
		player.setFrozenTicks(0);
		player.setVelocity(Vec3d.ZERO);
	}

	private static void tickActive(ServerPlayerEntity player, ServerState serverState) {
		float drain = ShadowVeilState.PASSIVE_DRAIN + (serverState.shadowSprinting ? ShadowVeilState.SPRINT_DRAIN : 0.0F);
		serverState.stamina = Math.max(0.0F, serverState.stamina - drain);
		serverState.syncDirty = true;
		if (serverState.stamina <= 0.0F) {
			startExiting(player, serverState, true);
			return;
		}
		ServerWorld world = player.getServerWorld();
		if (player.age % 5 == 0) {
			// Pure black smoke haze around the shadow form (no soul/spirit particles).
			world.spawnParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.45, 0.45, 0.45, 0.01);
			world.spawnParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 0.7, player.getZ(), 1, 0.35, 0.35, 0.35, 0.005);
		}
		if (serverState.shadowSprinting && player.age % 40 == 0) {
			world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.PLAYERS, 0.35F, 0.6F);
		}
		if (player.age % 100 == 0) {
			world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.PLAYERS, 0.3F, 0.7F);
		}
	}

	/**
	 * Sinks the server side player to the shared shadow depth using the same easing as the client.
	 */
	private static void applyDepth(ServerPlayerEntity player, ServerState serverState, ShadowPhase phase) {
		double target;
		if (phase == ShadowPhase.ACTIVE) {
			// The body stays exactly one block below the standing surface of the current column,
			// never deeper. The client drives horizontal movement and sends it in move packets.
			target = ShadowVeilState.surfaceY(player.getServerWorld(), player.getX(), player.getZ()) - ShadowVeilState.SHADOW_DEPTH;
		} else if (phase == ShadowPhase.EXITING) {
			int elapsed = ShadowVeilState.EXIT_TICKS - serverState.transitionTicks;
			float progress = ShadowVeilState.easeInQuad(ShadowVeilState.enterProgress(elapsed, ShadowVeilState.EXIT_TICKS));
			double startY = serverState.exitStartY;
			target = net.minecraft.util.math.MathHelper.lerp(progress, startY, serverState.entryY);
		} else if (phase == ShadowPhase.ENTERING) {
			int elapsed = ShadowVeilState.ENTER_TICKS - serverState.transitionTicks;
			float progress = ShadowVeilState.easeOutQuad(ShadowVeilState.enterProgress(elapsed, ShadowVeilState.ENTER_TICKS));
			double deep = ShadowVeilState.shadowY(player.getServerWorld(), serverState.entryY, player.getX(), player.getZ());
			target = net.minecraft.util.math.MathHelper.lerp(progress, serverState.entryY, deep);
		} else {
			return;
		}
		player.setPosition(player.getX(), target, player.getZ());
	}

	private static void tickNormal(ServerPlayerEntity player, ServerState serverState) {
		if (serverState.stamina < ShadowVeilState.MAX_STAMINA) {
			serverState.stamina = Math.min(ShadowVeilState.MAX_STAMINA, serverState.stamina + ShadowVeilState.REGEN_PER_TICK);
			serverState.syncDirty = true;
		}
		if (serverState.diveCooldown > 0) {
			serverState.diveCooldown--;
		}
		boolean canAutoDive = serverState.autoDive
			&& serverState.diveCooldown <= 0
			&& serverState.stamina >= ShadowVeilState.DIVE_COST
			&& player.isSprinting()
			&& player.isOnGround()
			&& !player.hasVehicle()
			&& !player.isSpectator()
			&& !player.isSleeping()
			&& !player.isTouchingWater();
		if (canAutoDive) {
			double dx = serverState.hasLast ? player.getX() - serverState.lastX : 0.0;
			double dz = serverState.hasLast ? player.getZ() - serverState.lastZ : 0.0;
			if (dx * dx + dz * dz > 0.012) {
				serverState.sprintTicks++;
				if (serverState.sprintTicks >= ShadowVeilState.SPRINT_TRIGGER_TICKS) {
					serverState.sprintTicks = 0;
					startEntering(player, serverState, true);
				}
			} else {
				serverState.sprintTicks = 0;
			}
		} else {
			serverState.sprintTicks = 0;
		}
	}

	public static boolean startEntering(ServerPlayerEntity player, ServerState serverState, boolean dive) {
		if (ShadowVeilState.getPhase(player) != ShadowPhase.NONE || player.isSpectator()) {
			return false;
		}
		serverState.stamina = Math.max(0.0F, serverState.stamina - ShadowVeilState.DIVE_COST);
		serverState.transitionTicks = ShadowVeilState.ENTER_TICKS;
		serverState.sprintTicks = 0;
		serverState.shadowSprinting = false;
		serverState.entryX = player.getX();
		serverState.entryY = player.getY();
		serverState.entryZ = player.getZ();
		serverState.syncDirty = true;
		setPhase(player, ShadowPhase.ENTERING);
		keepShadowState(player);
		player.stopUsingItem();
		if (player.isSleeping()) {
			player.wakeUp();
		}
		if (player.getAbilities().flying) {
			player.getAbilities().flying = false;
			player.sendAbilitiesUpdate();
		}
		clearMobTargets(player);
		ServerWorld world = player.getServerWorld();
		double x = player.getX();
		double y = player.getY();
		double z = player.getZ();
		world.playSound(null, x, y, z, SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.PLAYERS, 0.5F, 0.5F);
		spawnBlackSmoke(world, x, y + 0.6, z, 36, 0.5, 0.6, 0.5, 0.05);
		player.sendMessage(
			Text.translatable(dive ? "shadowveil.message.dive" : "shadowveil.message.entering").formatted(Formatting.LIGHT_PURPLE),
			true
		);
		return true;
	}

	public static boolean startExiting(ServerPlayerEntity player, ServerState serverState, boolean forced) {
		ShadowPhase phase = ShadowVeilState.getPhase(player);
		if (phase != ShadowPhase.ACTIVE && phase != ShadowPhase.ENTERING) {
			return false;
		}
		serverState.transitionTicks = ShadowVeilState.EXIT_TICKS;
		serverState.exitStartY = player.getY();
		serverState.shadowSprinting = false;
		serverState.diveCooldown = forced ? ShadowVeilState.EXHAUSTED_COOLDOWN : ShadowVeilState.EXIT_COOLDOWN;
		serverState.syncDirty = true;
		setPhase(player, ShadowPhase.EXITING);
		keepShadowState(player);
		ServerWorld world = player.getServerWorld();
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_PORTAL_TRAVEL, SoundCategory.PLAYERS, 0.5F, 0.7F);
		spawnBlackSmoke(world, player.getX(), player.getY() + 0.6, player.getZ(), 24, 0.45, 0.5, 0.45, 0.04);
		player.sendMessage(
			Text.translatable(forced ? "shadowveil.message.stamina_depleted" : "shadowveil.message.exiting")
				.formatted(forced ? Formatting.RED : Formatting.LIGHT_PURPLE),
			true
		);
		return true;
	}

	private static void finishExit(ServerPlayerEntity player, ServerState serverState) {
		setPhase(player, ShadowPhase.NONE);
		player.noClip = false;
		player.setNoGravity(false);
		player.setVelocity(Vec3d.ZERO);
		player.fallDistance = 0.0F;
		player.setSprinting(false);
		serverState.transitionTicks = 0;
		serverState.shadowSprinting = false;
		serverState.sprintTicks = 0;
		serverState.syncDirty = true;
		ServerWorld world = player.getServerWorld();
		if (!world.isSpaceEmpty(player, player.getBoundingBox())) {
			player.setPosition(player.getX(), findSafeYAbove(player), player.getZ());
		}
		world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.PLAYERS, 0.45F, 1.3F);
		spawnBlackSmoke(world, player.getX(), player.getY() + 0.6, player.getZ(), 28, 0.45, 0.5, 0.45, 0.04);
		player.sendMessage(Text.translatable("shadowveil.message.exited").formatted(Formatting.GRAY), true);
	}

	public static void handleAction(ServerPlayerEntity player, ShadowActionC2SPayload payload) {
		ServerState serverState = state(player);
		switch (payload.action()) {
			case ShadowActionC2SPayload.ACTION_TOGGLE -> toggle(player, serverState);
			case ShadowActionC2SPayload.ACTION_CYCLE_MORPH -> cycleMorph(player);
			case ShadowActionC2SPayload.ACTION_SET_SPRINT ->
				serverState.shadowSprinting = ShadowVeilState.getPhase(player) == ShadowPhase.ACTIVE && payload.flag();
			default -> {
			}
		}
	}

	private static void toggle(ServerPlayerEntity player, ServerState serverState) {
		ShadowPhase phase = ShadowVeilState.getPhase(player);
		if (phase == ShadowPhase.NONE) {
			if (player.isSpectator()) {
				return;
			}
			if (!player.isOnGround() || player.hasVehicle() || player.isSleeping() || player.isTouchingWater()) {
				player.sendMessage(Text.translatable("shadowveil.message.need_ground").formatted(Formatting.RED), true);
				return;
			}
			if (serverState.stamina < ShadowVeilState.DIVE_COST) {
				player.sendMessage(
					Text.translatable("shadowveil.message.not_enough_stamina", (int) ShadowVeilState.DIVE_COST).formatted(Formatting.RED),
					true
				);
				player.getServerWorld().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 0.6F, 1.0F);
				return;
			}
			startEntering(player, serverState, false);
		} else if (phase == ShadowPhase.ACTIVE) {
			startExiting(player, serverState, false);
		}
	}

	private static void cycleMorph(ServerPlayerEntity player) {
		if (ShadowVeilState.getPhase(player) != ShadowPhase.ACTIVE) {
			player.sendMessage(Text.translatable("shadowveil.message.morph_only_shadow").formatted(Formatting.RED), true);
			return;
		}
		applyMorph(player, ShadowVeilState.getMorph(player).next());
	}

	public static void applyMorph(ServerPlayerEntity player, MorphType morph) {
		((ShadowPlayer) player).shadowveil$setMorph(morph);
		ServerWorld world = player.getServerWorld();
		world.playSound(null, player.getX(), player.getY(), player.getZ(), morphSound(morph), SoundCategory.PLAYERS, 0.6F, 1.0F);
		spawnBlackSmoke(world, player.getX(), player.getY() + 0.9, player.getZ(), 24, 0.5, 0.6, 0.5, 0.04);
		player.sendMessage(
			Text.translatable("shadowveil.message.morph_changed", Text.translatable(morph.getTranslationKey())).formatted(Formatting.LIGHT_PURPLE),
			true
		);
	}

	private static SoundEvent morphSound(MorphType morph) {
		return switch (morph) {
			case BAT -> SoundEvents.ENTITY_PHANTOM_FLAP;
			case SPIDER -> SoundEvents.ENTITY_SPIDER_AMBIENT;
			case ENDERMAN -> SoundEvents.ENTITY_ENDERMAN_TELEPORT;
			default -> SoundEvents.BLOCK_PORTAL_TRAVEL;
		};
	}

	/**
	 * Pure black haze for the shadow form: vanilla smoke particles only.
	 */
	private static void spawnBlackSmoke(ServerWorld world, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
		world.spawnParticles(ParticleTypes.SMOKE, x, y, z, count, dx, dy, dz, speed);
		world.spawnParticles(ParticleTypes.LARGE_SMOKE, x, y, z, Math.max(1, count / 3), dx * 0.8, dy * 0.8, dz * 0.8, speed * 0.7);
	}

	private static void clearMobTargets(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();
		List<MobEntity> mobs = world.getEntitiesByClass(
			MobEntity.class,
			player.getBoundingBox().expand(48.0),
			mob -> mob.getTarget() == player
		);
		for (MobEntity mob : mobs) {
			mob.setTarget(null);
		}
	}

	public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
		if (entity instanceof PlayerEntity player && ShadowVeilState.isShadowed(player)) {
			return source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL);
		}
		return true;
	}

	public static void afterDeath(LivingEntity entity, DamageSource source) {
		if (entity instanceof ServerPlayerEntity player) {
			resetPlayer(player);
			STATES.put(player.getUuid(), new ServerState());
		}
	}

	private static void resetPlayer(ServerPlayerEntity player) {
		((ShadowPlayer) player).shadowveil$setPhase(ShadowPhase.NONE);
		((ShadowPlayer) player).shadowveil$setMorph(MorphType.NONE);
		player.noClip = false;
		player.setNoGravity(false);
		player.setVelocity(Vec3d.ZERO);
		player.fallDistance = 0.0F;
	}

	public static void onJoin(ServerPlayerEntity player) {
		ShadowPlayer shadowPlayer = (ShadowPlayer) player;
		shadowPlayer.shadowveil$setPhase(ShadowPhase.NONE);
		shadowPlayer.shadowveil$setMorph(MorphType.NONE);
		ServerState serverState = new ServerState();
		STATES.put(player.getUuid(), serverState);
		if (!player.getServerWorld().isSpaceEmpty(player, player.getBoundingBox())) {
			double safeY = findSafeYAbove(player);
			if (safeY > player.getY()) {
				player.networkHandler.requestTeleport(player.getX(), safeY, player.getZ(), player.getYaw(), player.getPitch());
			}
		}
		ServerPlayNetworking.send(player, new ShadowSyncS2CPayload(serverState.stamina, serverState.autoDive));
	}

	private static double findSafeYAbove(ServerPlayerEntity player) {
		ServerWorld world = player.getServerWorld();
		double startY = Math.floor(player.getY());
		double maxY = (double) world.getTopY() - 2.0;
		for (double y = startY; y <= maxY; y += 1.0) {
			Box box = player.getBoundingBox().offset(0.0, y - player.getY(), 0.0);
			if (world.isSpaceEmpty(player, box)) {
				return y;
			}
		}
		return player.getY();
	}

	public static void onLeave(ServerPlayerEntity player) {
		ServerState serverState = STATES.remove(player.getUuid());
		ShadowPlayer shadowPlayer = (ShadowPlayer) player;
		if (serverState != null && shadowPlayer.shadowveil$getPhase() != ShadowPhase.NONE) {
			shadowPlayer.shadowveil$setPhase(ShadowPhase.NONE);
			player.noClip = false;
			player.setNoGravity(false);
			player.setVelocity(Vec3d.ZERO);
			player.fallDistance = 0.0F;
			player.refreshPositionAndAngles(serverState.entryX, serverState.entryY, serverState.entryZ, player.getYaw(), player.getPitch());
		}
	}

	public static void afterRespawn(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
		STATES.remove(oldPlayer.getUuid());
		ShadowPlayer shadowPlayer = (ShadowPlayer) newPlayer;
		shadowPlayer.shadowveil$setPhase(ShadowPhase.NONE);
		shadowPlayer.shadowveil$setMorph(MorphType.NONE);
		ServerState serverState = new ServerState();
		STATES.put(newPlayer.getUuid(), serverState);
		ServerPlayNetworking.send(newPlayer, new ShadowSyncS2CPayload(serverState.stamina, serverState.autoDive));
	}

	public static boolean forceEnter(ServerPlayerEntity player) {
		ServerState serverState = state(player);
		if (ShadowVeilState.getPhase(player) != ShadowPhase.NONE || player.isSpectator()) {
			return false;
		}
		serverState.stamina = Math.max(serverState.stamina, ShadowVeilState.DIVE_COST);
		return startEntering(player, serverState, false);
	}

	public static boolean forceExit(ServerPlayerEntity player) {
		ServerState serverState = state(player);
		return startExiting(player, serverState, false);
	}

	public static void setStamina(ServerPlayerEntity player, float value) {
		ServerState serverState = state(player);
		serverState.stamina = MathHelper.clamp(value, 0.0F, ShadowVeilState.MAX_STAMINA);
		serverState.syncDirty = true;
	}

	public static void setAutoDive(ServerPlayerEntity player, boolean enabled) {
		ServerState serverState = state(player);
		serverState.autoDive = enabled;
		serverState.syncDirty = true;
	}
}
