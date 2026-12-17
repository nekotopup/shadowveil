package com.nekotopup.shadowveil;

/**
 * Duck interface implemented on {@code PlayerEntity} through a mixin.
 * Phase, morph and skill levels are backed by vanilla tracked data (synchronized to all clients);
 * essence and the skill tree are saved to the player's NBT.
 */
public interface ShadowPlayer {
	ShadowPhase shadowveil$getPhase();

	void shadowveil$setPhase(ShadowPhase phase);

	MorphType shadowveil$getMorph();

	void shadowveil$setMorph(MorphType morph);

	int shadowveil$getSkillLevel(int skill);

	void shadowveil$setSkillLevel(int skill, int level);

	int shadowveil$getSelectedSkill();

	void shadowveil$setSelectedSkill(int skill);

	float shadowveil$getEssence();

	void shadowveil$setEssence(float essence);

	default boolean shadowveil$isShadowed() {
		return this.shadowveil$getPhase() != ShadowPhase.NONE;
	}
}
