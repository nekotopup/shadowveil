package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setPos(Vec3d pos);

	/**
	 * While the body sinks one block into the ground, the camera position stays exactly at the
	 * viewpoint the player had right before entering the shadow form. Only the look direction
	 * (yaw/pitch) keeps following the mouse.
	 */
	@Inject(method = "update", at = @At("RETURN"))
	private void shadowveil$freezeCamera(
		BlockView area,
		Entity focusedEntity,
		boolean thirdPerson,
		boolean inverseView,
		float tickDelta,
		CallbackInfo ci
	) {
		if (ShadowClientState.phase == ShadowPhase.NONE || !(focusedEntity instanceof ClientPlayerEntity)) {
			return;
		}
		this.setPos(new Vec3d(ShadowClientState.camX, ShadowClientState.camY, ShadowClientState.camZ));
	}
}
