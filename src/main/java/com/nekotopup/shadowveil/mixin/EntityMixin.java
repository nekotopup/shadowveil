package com.nekotopup.shadowveil.mixin;

import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MovementType;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
	/**
	 * Keeps the shadow form anchored below the surface: the player can never drift back above it.
	 */
	@Inject(method = "move(Lnet/minecraft/entity/MovementType;Lnet/minecraft/util/math/Vec3d;)V", at = @At("TAIL"))
	private void shadowveil$keepBelowSurface(MovementType movementType, Vec3d movement, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (!ShadowVeilState.isShadowed(self)) {
			return;
		}
		double surface = ShadowVeilState.surfaceY(self.getEntityWorld(), self.getX(), self.getZ());
		double limit = surface - 0.2;
		if (self.getY() > limit) {
			self.setPosition(self.getX(), limit, self.getZ());
			self.setVelocity(Vec3d.ZERO);
		}
	}
}
