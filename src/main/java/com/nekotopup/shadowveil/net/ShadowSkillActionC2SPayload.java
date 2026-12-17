package com.nekotopup.shadowveil.net;

import com.nekotopup.shadowveil.ShadowVeil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Client -> server: spend one essence point on a skill, or reset all skills.
 * action 0 = upgrade (argument = skill id), action 1 = reset.
 */
public record ShadowSkillActionC2SPayload(int action, int argument) implements CustomPayload {
	public static final int ACTION_UPGRADE = 0;
	public static final int ACTION_RESET = 1;

	public static final CustomPayload.Id<ShadowSkillActionC2SPayload> ID = new CustomPayload.Id<>(
		Identifier.of(ShadowVeil.MOD_ID, "skill_action")
	);

	public static final PacketCodec<PacketByteBuf, ShadowSkillActionC2SPayload> CODEC = PacketCodec.of(
		(payload, buf) -> {
			buf.writeVarInt(payload.action());
			buf.writeVarInt(payload.argument());
		},
		buf -> new ShadowSkillActionC2SPayload(buf.readVarInt(), buf.readVarInt())
	);

	@Override
	public CustomPayload.Id<? extends CustomPayload> getId() {
		return ID;
	}
}
