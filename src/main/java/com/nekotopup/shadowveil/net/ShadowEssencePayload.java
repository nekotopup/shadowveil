package com.nekotopup.shadowveil.net;

import com.nekotopup.shadowveil.ShadowVeil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Server -> client: how many shadow essence points the player currently owns.
 */
public record ShadowEssencePayload(int essence) implements CustomPayload {
	public static final CustomPayload.Id<ShadowEssencePayload> ID = new CustomPayload.Id<>(
		Identifier.of(ShadowVeil.MOD_ID, "essence")
	);

	public static final PacketCodec<PacketByteBuf, ShadowEssencePayload> CODEC = PacketCodec.of(
		(payload, buf) -> buf.writeVarInt(payload.essence()),
		buf -> new ShadowEssencePayload(buf.readVarInt())
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
