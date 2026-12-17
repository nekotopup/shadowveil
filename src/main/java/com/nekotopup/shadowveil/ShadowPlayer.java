package com.nekotopup.shadowveil;

/**
 * Duck interface implemented on {@code PlayerEntity} through a mixin.
 * The data is backed by vanilla tracked data, so it is synchronized for every player.
 */
public interface ShadowPlayer {
	ShadowPhase shadowveil$getPhase();

	void shadowveil$setPhase(ShadowPhase phase);

	MorphType shadowveil$getMorph();

	void shadowveil$setMorph(MorphType morph);

	default boolean shadowveil$isShadowed() {
		return this.shadowveil$getPhase() != ShadowPhase.NONE;
	}
}
