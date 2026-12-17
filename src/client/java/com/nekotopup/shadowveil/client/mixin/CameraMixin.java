package com.nekotopup.shadowveil.client.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.client.ShadowClientState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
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
	private Vec3d pos;

	@Shadow
	protected abstract void setPos(Vec3d pos);

	/**
	 * The shadow body sinks one block below the surface, but the point of view stays above ground:
	 * the camera is lifted by the exact sink offset, so it keeps hovering at the entry height.
	 */
	@Inject(method = "update", at = @At("RETURN"))
	private void shadowveil$keepCameraAboveSurface(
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
		double entityY = MathHelper.lerp((double) tickDelta, focusedEntity.prevY, focusedEntity.getY());
		double lift = ShadowClientState.entryY - entityY;
		if (lift > 0.0) {
			this.setPos(new Vec3d(this.pos.x, this.pos.y + lift, this.pos.z));
		}
	}
}
