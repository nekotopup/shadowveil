package com.nekotopup.shadowveil.mixin;

import com.nekotopup.shadowveil.MorphType;
import com.nekotopup.shadowveil.ShadowPhase;
import com.nekotopup.shadowveil.ShadowPlayer;
import com.nekotopup.shadowveil.ShadowSkills;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements ShadowPlayer {
	@Unique
	private static final TrackedData<Integer> shadowveil_SHADOW_DATA = DataTracker.registerData(
		PlayerEntity.class, TrackedDataHandlerRegistry.INTEGER
	);
	@Unique
	private static final String shadowveil_KEY_ESSENCE = "ShadowveilEssence";
	@Unique
	private static final String shadowveil_KEY_SKILL = "ShadowveilSkill";
	@Unique
	private static final String shadowveil_KEY_SELECTED = "ShadowveilSelected";

	@Unique
	private float shadowveil_essence = 0.0F;

	@Inject(method = "initDataTracker", at = @At("TAIL"))
	private void shadowveil$registerData(DataTracker.Builder builder, CallbackInfo ci) {
		builder.add(shadowveil_SHADOW_DATA, 0);
	}

	@Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
	private void shadowveil$readNbt(NbtCompound nbt, CallbackInfo ci) {
		if (nbt.contains(shadowveil_KEY_ESSENCE)) {
			this.shadowveil_essence = nbt.getFloat(shadowveil_KEY_ESSENCE);
		}
		for (int skill = 0; skill < ShadowSkills.SKILL_COUNT; skill++) {
			String key = shadowveil_KEY_SKILL + skill;
			if (nbt.contains(key)) {
				this.shadowveil$setSkillLevel(skill, nbt.getInt(key));
			}
		}
		if (nbt.contains(shadowveil_KEY_SELECTED)) {
			this.shadowveil$setSelectedSkill(nbt.getInt(shadowveil_KEY_SELECTED));
		}
	}

	@Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
	private void shadowveil$writeNbt(NbtCompound nbt, CallbackInfo ci) {
		nbt.putFloat(shadowveil_KEY_ESSENCE, this.shadowveil_essence);
		for (int skill = 0; skill < ShadowSkills.SKILL_COUNT; skill++) {
			nbt.putInt(shadowveil_KEY_SKILL + skill, this.shadowveil$getSkillLevel(skill));
		}
		nbt.putInt(shadowveil_KEY_SELECTED, this.shadowveil$getSelectedSkill());
	}

	@Unique
	private int shadowveil$data() {
		return ((PlayerEntity) (Object) this).getDataTracker().get(shadowveil_SHADOW_DATA);
	}

	@Unique
	private void shadowveil$setData(int value) {
		((PlayerEntity) (Object) this).getDataTracker().set(shadowveil_SHADOW_DATA, value);
	}

	@Override
	public ShadowPhase shadowveil$getPhase() {
		return ShadowPhase.fromId(this.shadowveil$data() & 3);
	}

	@Override
	public void shadowveil$setPhase(ShadowPhase phase) {
		this.shadowveil$setData((this.shadowveil$data() & ~3) | (phase.getId() & 3));
	}

	@Override
	public MorphType shadowveil$getMorph() {
		return MorphType.fromId((this.shadowveil$data() >> 2) & 3);
	}

	@Override
	public void shadowveil$setMorph(MorphType morph) {
		this.shadowveil$setData((this.shadowveil$data() & ~12) | ((morph.getId() & 3) << 2));
	}

	@Override
	public int shadowveil$getSkillLevel(int skill) {
		int clamped = MathHelper.clamp(skill, 0, ShadowSkills.SKILL_COUNT - 1);
		return (this.shadowveil$data() >> (4 + clamped * 2)) & 3;
	}

	@Override
	public void shadowveil$setSkillLevel(int skill, int level) {
		int clamped = MathHelper.clamp(skill, 0, ShadowSkills.SKILL_COUNT - 1);
		int shift = 4 + clamped * 2;
		int value = MathHelper.clamp(level, 0, ShadowSkills.MAX_LEVEL);
		this.shadowveil$setData((this.shadowveil$data() & ~(3 << shift)) | (value << shift));
	}

	@Override
	public int shadowveil$getSelectedSkill() {
		return (this.shadowveil$data() >> 10) & 3;
	}

	@Override
	public void shadowveil$setSelectedSkill(int skill) {
		int value = MathHelper.clamp(skill, 0, ShadowSkills.SKILL_COUNT - 1);
		this.shadowveil$setData((this.shadowveil$data() & ~(3 << 10)) | (value << 10));
	}

	@Override
	public float shadowveil$getEssence() {
		return this.shadowveil_essence;
	}

	@Override
	public void shadowveil$setEssence(float essence) {
		this.shadowveil_essence = Math.max(0.0F, essence);
	}
}
