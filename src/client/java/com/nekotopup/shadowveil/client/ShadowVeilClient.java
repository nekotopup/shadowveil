package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.ShadowKeys;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowSurface;
import com.nekotopup.shadowveil.ShadowVeilState;
import com.nekotopup.shadowveil.client.screen.ShadowSkillScreen;
import com.nekotopup.shadowveil.net.ShadowActionC2SPayload;
import com.nekotopup.shadowveil.net.ShadowOrbDataPayload;
import com.nekotopup.shadowveil.net.ShadowSyncS2CPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.lwjgl.glfw.GLFW;

public final class ShadowVeilClient implements ClientModInitializer {
	public static KeyBinding shadowKey;
	public static KeyBinding morphKey;
	public static KeyBinding skillsKey;

	private boolean sprintPrev = false;
	private boolean perspectiveSwitched = false;
	private Perspective savedPerspective = Perspective.FIRST_PERSON;

	@Override
	public void onInitializeClient() {
		shadowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			ShadowKeys.TOGGLE, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, ShadowKeys.CATEGORY
		));
		morphKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			ShadowKeys.MORPH, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, ShadowKeys.CATEGORY
		));
		skillsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			ShadowKeys.SKILLS, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, ShadowKeys.CATEGORY
		));

		ClientPlayNetworking.registerGlobalReceiver(ShadowSyncS2CPayload.ID, (payload, context) -> {
			ShadowClientState.stamina = payload.stamina();
			ShadowClientState.maxStamina = payload.maxStamina();
			ShadowClientState.autoDive = payload.autoDive();
			ShadowClientState.essence = payload.essence();
		});
		ClientPlayNetworking.registerGlobalReceiver(ShadowOrbDataPayload.ID, (payload, context) -> {
			ShadowOrbRenderer.setOrbs(payload);
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ShadowClientState.reset();
			ShadowOrbRenderer.clear();
			this.perspectiveSwitched = false;
		});

		ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
	}

	private void onEndTick(MinecraftClient client) {
		if (client.player == null || client.getNetworkHandler() == null) {
			ShadowClientState.reset();
			ShadowOrbRenderer.clear();
			return;
		}
		while (skillsKey.wasPressed()) {
			if (client.currentScreen == null) {
				client.setScreen(new ShadowSkillScreen());
			}
		}
		while (shadowKey.wasPressed()) {
			sendAction(ShadowActionC2SPayload.ACTION_TOGGLE, false);
		}
		while (morphKey.wasPressed()) {
			sendAction(ShadowActionC2SPayload.ACTION_CYCLE_MORPH, false);
		}
		boolean sprinting = client.options.sprintKey.isPressed();
		if (sprinting != sprintPrev) {
			sprintPrev = sprinting;
			sendAction(ShadowActionC2SPayload.ACTION_SET_SPRINT, sprinting);
		}
		ShadowClientState.tick(client);
		ShadowOrbRenderer.tick(client);
		updatePerspective(client);
		if (ShadowClientState.phase == ShadowPhase.ACTIVE) {
			applyShadowMovement(client, client.player);
		} else {
			applyTransitionDepth(client, client.player);
		}
	}

	private void sendAction(byte action, boolean flag) {
		if (ClientPlayNetworking.canSend(ShadowActionC2SPayload.ID)) {
			ClientPlayNetworking.send(new ShadowActionC2SPayload(action, flag));
		}
	}

	/**
	 * First person is switched to third person while shadowed so the morph and the sinking body
	 * stay visible, then restored when leaving the shadow form.
	 */
	private void updatePerspective(MinecraftClient client) {
		GameOptions options = client.options;
		if (ShadowClientState.phase != ShadowPhase.NONE) {
			if (!this.perspectiveSwitched && options.getPerspective().isFirstPerson()) {
				this.savedPerspective = options.getPerspective();
				options.setPerspective(Perspective.THIRD_PERSON_BACK);
				this.perspectiveSwitched = true;
			}
		} else if (this.perspectiveSwitched) {
			options.setPerspective(this.savedPerspective);
			this.perspectiveSwitched = false;
		}
	}

	/**
	 * Entering / exiting: eased vertical interpolation. Entering goes from the entry surface step
	 * to one block below it; exiting goes from the current body Y back to the surface step.
	 */
	private static void applyTransitionDepth(MinecraftClient client, ClientPlayerEntity player) {
		if (ShadowClientState.phase == ShadowPhase.NONE) {
			return;
		}
		double target;
		if (ShadowClientState.phase == ShadowPhase.EXITING) {
			float progress = ShadowVeilState.easeInQuad(
				ShadowVeilState.enterProgress(ShadowClientState.phaseTicks, ShadowVeilState.EXIT_TICKS)
			);
			target = MathHelper.lerp(progress, ShadowClientState.exitStartY, ShadowClientState.surfaceY);
		} else {
			double deep = ShadowClientState.surfaceY - ShadowVeilState.SHADOW_DEPTH;
			float progress = ShadowVeilState.easeOutQuad(
				ShadowVeilState.enterProgress(ShadowClientState.phaseTicks, ShadowVeilState.ENTER_TICKS)
			);
			target = MathHelper.lerp(progress, ShadowClientState.entryY, deep);
		}
		player.setPosition(player.getX(), target, player.getZ());
		player.setVelocity(Vec3d.ZERO);
	}

	/**
	 * Active shadow form: WASD moves horizontally through blocks. The body stays exactly one block
	 * below the current surface step: walking onto a block that is one block higher raises the
	 * shadow by one block too (smoothly, max 1 block per tick). Skill level "Swiftness" raises the
	 * horizontal speed; holding sprint raises it further (the server drains extra stamina).
	 */
	private static void applyShadowMovement(MinecraftClient client, ClientPlayerEntity player) {
		GameOptions options = client.options;
		double forward = (options.forwardKey.isPressed() ? 1.0 : 0.0) - (options.backKey.isPressed() ? 1.0 : 0.0);
		double strafe = (options.leftKey.isPressed() ? 1.0 : 0.0) - (options.rightKey.isPressed() ? 1.0 : 0.0);
		boolean sprint = options.sprintKey.isPressed();

		World world = player.getEntityWorld();
		ShadowClientState.surfaceY = ShadowSurface.nextSurface(
			world, player.getX(), player.getZ(), ShadowClientState.surfaceY
		);
		double targetY = ShadowClientState.surfaceY - ShadowVeilState.SHADOW_DEPTH;

		double speed = (sprint ? 0.5 : 0.28) * ShadowClientState.getSpeedMultiplier(client);
		double sin = Math.sin(Math.toRadians(player.getYaw()));
		double cos = Math.cos(Math.toRadians(player.getYaw()));
		double vx = -sin * forward + cos * strafe;
		double vz = cos * forward + sin * strafe;
		double length = Math.sqrt(vx * vx + vz * vz);
		if (length > 1.0E-4) {
			vx = vx / length * speed;
			vz = vz / length * speed;
		}

		player.setPosition(player.getX(), targetY, player.getZ());
		player.setVelocity(vx, 0.0, vz);
		player.setOnGround(false);
		player.fallDistance = 0.0F;
	}
}
