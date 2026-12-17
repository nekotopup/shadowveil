package com.nekotopup.shadowveil.mixin;

import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.TargetPredicate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetPredicate.class)
public abstract class TargetPredicateMixin {
	/**
	 * Vanilla mob targeting runs through {@link TargetPredicate#test}; shadows are untouchable.
	 */
	@Inject(method = "test", at = @At("HEAD"), cancellable = true)
	private void shadowveil$ignoreShadows(LivingEntity baseEntity, LivingEntity targetEntity, CallbackInfoReturnable<Boolean> cir) {
		if (ShadowVeilState.isShadowed(targetEntity)) {
			cir.setReturnValue(false);
		}
	}
}
