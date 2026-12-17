package com.nekotopup.shadowveil.mixin;

import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.MorphType;
import com.nekotopup.shadowveil.ShadowPlayer;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements ShadowPlayer {
	@Unique
	private static final TrackedData<Byte> shadowveil_SHADOW_DATA = DataTracker.registerData(
		PlayerEntity.class, TrackedDataHandlerRegistry.BYTE
	);

	@Inject(method = "initDataTracker", at = @At("TAIL"))
	private void shadowveil$registerData(DataTracker.Builder builder, CallbackInfo ci) {
		builder.add(shadowveil_SHADOW_DATA, (byte) 0);
	}

	@Unique
	private static byte pack(ShadowPhase phase, MorphType morph) {
		return (byte) ((phase.getId() & 3) | ((morph.getId() & 3) << 2));
	}

	@Override
	public ShadowPhase shadowveil$getPhase() {
		return ShadowPhase.fromId(((PlayerEntity) (Object) this).getDataTracker().get(shadowveil_SHADOW_DATA));
	}

	@Override
	public void shadowveil$setPhase(ShadowPhase phase) {
		((PlayerEntity) (Object) this).getDataTracker().set(shadowveil_SHADOW_DATA, pack(phase, this.shadowveil$getMorph()));
	}

	@Override
	public MorphType shadowveil$getMorph() {
		return MorphType.fromId(((PlayerEntity) (Object) this).getDataTracker().get(shadowveil_SHADOW_DATA) >> 2);
	}

	@Override
	public void shadowveil$setMorph(MorphType morph) {
		((PlayerEntity) (Object) this).getDataTracker().set(shadowveil_SHADOW_DATA, pack(this.shadowveil$getPhase(), morph));
	}
}
