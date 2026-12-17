package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowVeilState;
import com.nekotopup.shadowveil.net.ShadowActionC2SPayload;
import com.nekotopup.shadowveil.net.ShadowSyncS2CPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public final class ShadowVeilClient implements ClientModInitializer {
	public static KeyBinding shadowKey;
	public static KeyBinding morphKey;

	private boolean sprintPrev = false;

	@Override
	public void onInitializeClient() {
		shadowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.shadowveil.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.shadowveil"
		));
		morphKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.shadowveil.morph", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.shadowveil"
		));

		ClientPlayNetworking.registerGlobalReceiver(ShadowSyncS2CPayload.ID, (payload, context) -> {
			ShadowClientState.stamina = payload.stamina();
			ShadowClientState.autoDive = payload.autoDive();
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ShadowClientState.reset());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null || client.getNetworkHandler() == null) {
				ShadowClientState.reset();
				return;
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
			applyClientDepth(client);
		});
	}

	private void sendAction(byte action, boolean flag) {
		if (ClientPlayNetworking.canSend(ShadowActionC2SPayload.ID)) {
			ClientPlayNetworking.send(new ShadowActionC2SPayload(action, flag));
		}
	}

	/**
	 * The owning client predicts its own player position. While shadowed, both the server and this
	 * client sink to the shared shadow depth, so the camera follows the player underground.
	 */
	private static void applyClientDepth(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || ShadowClientState.phase == ShadowPhase.NONE) {
			return;
		}
		double target = ShadowVeilState.shadowTargetY(
			player.getEntityWorld(),
			ShadowClientState.entryY,
			player.getX(),
			player.getZ(),
			ShadowClientState.phase,
			ShadowClientState.phaseTicks
		);
		player.setPosition(player.getX(), target, player.getZ());
		player.setVelocity(Vec3d.ZERO);
	}
}
