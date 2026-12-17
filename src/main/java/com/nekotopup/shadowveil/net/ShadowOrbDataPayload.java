package com.nekotopup.shadowveil.net;

import com.nekotopup.shadowveil.ShadowVeil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: the positions of all currently unabsorbed black shadow orbs. The client
 * renders them as black shadow wisps (no entity or particle needed).
 */
public record ShadowOrbDataPayload(List<OrbPos> orbs) implements CustomPayload {
	public static final CustomPayload.Id<ShadowOrbDataPayload> ID = new CustomPayload.Id<>(
		Identifier.of(ShadowVeil.MOD_ID, "orbs")
	);

	public static final PacketCodec<PacketByteBuf, ShadowOrbDataPayload> CODEC = PacketCodec.of(
		(payload, buf) -> {
			buf.writeVarInt(payload.orbs().size());
			for (OrbPos orb : payload.orbs()) {
				buf.writeDouble(orb.x());
				buf.writeDouble(orb.y());
				buf.writeDouble(orb.z());
			}
		},
		buf -> {
			int size = buf.readVarInt();
			List<OrbPos> orbs = new ArrayList<>(size);
			for (int i = 0; i < size; i++) {
				orbs.add(new OrbPos(buf.readDouble(), buf.readDouble(), buf.readDouble()));
			}
			return new ShadowOrbDataPayload(orbs);
		}
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}

	public record OrbPos(double x, double y, double z) {
	}
}
