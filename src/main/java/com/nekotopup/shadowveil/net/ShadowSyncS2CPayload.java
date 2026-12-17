package com.nekotopup.shadowveil.net;

import com.nekotopup.shadowveil.ShadowVeil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ShadowSyncS2CPayload(float stamina, boolean autoDive) implements CustomPayload {
	public static final CustomPayload.Id<ShadowSyncS2CPayload> ID = new CustomPayload.Id<>(
		Identifier.of(ShadowVeil.MOD_ID, "sync")
	);

	public static final PacketCodec<PacketByteBuf, ShadowSyncS2CPayload> CODEC = PacketCodec.of(
		(payload, buf) -> {
			buf.writeFloat(payload.stamina());
			buf.writeBoolean(payload.autoDive());
		},
		buf -> new ShadowSyncS2CPayload(buf.readFloat(), buf.readBoolean())
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
