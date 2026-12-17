package com.nekotopup.shadowveil.net;

import com.nekotopup.shadowveil.ShadowVeil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ShadowActionC2SPayload(byte action, boolean flag) implements CustomPayload {
	public static final byte ACTION_TOGGLE = 0;
	public static final byte ACTION_CYCLE_MORPH = 1;
	public static final byte ACTION_SET_SPRINT = 2;
	/** Absorb shadow orbs on the surface (right click with the shadow orb item). */
	public static final byte ACTION_ABSORB = 3;

	public static final CustomPayload.Id<ShadowActionC2SPayload> ID = new CustomPayload.Id<>(
		Identifier.of(ShadowVeil.MOD_ID, "action")
	);

	public static final PacketCodec<PacketByteBuf, ShadowActionC2SPayload> CODEC = PacketCodec.of(
		(payload, buf) -> {
			buf.writeByte(payload.action());
			buf.writeBoolean(payload.flag());
		},
		buf -> new ShadowActionC2SPayload(buf.readByte(), buf.readBoolean())
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
