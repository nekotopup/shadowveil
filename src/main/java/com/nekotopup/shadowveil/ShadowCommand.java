package com.nekotopup.shadowveil;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ShadowCommand {
	private ShadowCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(CommandManager.literal("shadowveil")
			.executes(context -> status(context.getSource()))
			.then(CommandManager.literal("toggle").executes(context -> toggle(context.getSource())))
			.then(CommandManager.literal("enter").executes(context -> enter(context.getSource())))
			.then(CommandManager.literal("exit").executes(context -> exit(context.getSource())))
			.then(CommandManager.literal("status").executes(context -> status(context.getSource())))
			.then(CommandManager.literal("morph")
				.then(CommandManager.argument("form", StringArgumentType.word())
					.executes(context -> morph(context.getSource(), StringArgumentType.getString(context, "form")))))
			.then(CommandManager.literal("stamina")
				.then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0F, 200.0F))
					.executes(context -> stamina(context.getSource(), FloatArgumentType.getFloat(context, "value")))))
			.then(CommandManager.literal("auto")
				.then(CommandManager.argument("enabled", StringArgumentType.word())
					.executes(context -> auto(context.getSource(), StringArgumentType.getString(context, "enabled")))))
			.then(CommandManager.literal("essence")
				.then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0F, 100000.0F))
					.executes(context -> essence(context.getSource(), FloatArgumentType.getFloat(context, "value")))))
			.then(CommandManager.literal("upgrade")
				.then(CommandManager.argument("skill", IntegerArgumentType.integer(0, ShadowSkills.SKILL_COUNT - 1))
					.executes(context -> upgrade(context.getSource(), IntegerArgumentType.getInteger(context, "skill")))))
			.then(CommandManager.literal("orb").executes(context -> orb(context.getSource())))
			.then(CommandManager.literal("absorb").executes(context -> absorb(context.getSource())))
			.then(CommandManager.literal("orbitem").executes(context -> orbItem(context.getSource())))
		);
	}

	private static int toggle(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ShadowPhase phase = ShadowVeilState.getPhase(player);
		if (phase == ShadowPhase.NONE) {
			if (ShadowManager.forceEnter(player)) {
				feedback(source, "shadowveil.message.command.entered", Formatting.LIGHT_PURPLE);
				return 1;
			}
			source.sendError(Text.translatable("shadowveil.message.command.already_shadow"));
			return 0;
		}
		if (phase != ShadowPhase.EXITING && ShadowManager.forceExit(player)) {
			feedback(source, "shadowveil.message.command.exited", Formatting.GRAY);
			return 1;
		}
		source.sendError(Text.translatable("shadowveil.message.command.not_shadow"));
		return 0;
	}

	private static int enter(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		if (ShadowVeilState.getPhase(player) != ShadowPhase.NONE) {
			source.sendError(Text.translatable("shadowveil.message.command.already_shadow"));
			return 0;
		}
		if (ShadowManager.forceEnter(player)) {
			feedback(source, "shadowveil.message.command.entered", Formatting.LIGHT_PURPLE);
			return 1;
		}
		return 0;
	}

	private static int exit(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		if (ShadowVeilState.getPhase(player) == ShadowPhase.NONE) {
			source.sendError(Text.translatable("shadowveil.message.command.not_shadow"));
			return 0;
		}
		if (ShadowManager.forceExit(player)) {
			feedback(source, "shadowveil.message.command.exited", Formatting.GRAY);
			return 1;
		}
		return 0;
	}

	private static int status(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ShadowManager.ServerState serverState = ShadowManager.state(player);
		source.sendFeedback(() -> Text.translatable(
			"shadowveil.message.command.status",
			Text.translatable(ShadowVeilState.getPhase(player).getTranslationKey()),
			Text.translatable(ShadowVeilState.getMorph(player).getTranslationKey()),
			(int) serverState.stamina,
			serverState.autoDive
				? Text.translatable("shadowveil.message.command.auto_on")
				: Text.translatable("shadowveil.message.command.auto_off")
		).formatted(Formatting.AQUA), false);
		source.sendFeedback(() -> Text.translatable(
			"shadowveil.message.command.skill_status",
			(int) ShadowVeilState.getEssence(player),
			ShadowVeilState.getSkillLevel(player, ShadowSkills.VITALITY),
			ShadowVeilState.getSkillLevel(player, ShadowSkills.SWIFTNESS),
			ShadowVeilState.getSkillLevel(player, ShadowSkills.RESONANCE),
			(int) ShadowVeilState.getMaxStamina(player)
		).formatted(Formatting.LIGHT_PURPLE), false);
		return 1;
	}

	private static int morph(ServerCommandSource source, String form) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		MorphType morph = MorphType.fromName(form);
		if (morph == null) {
			source.sendError(Text.translatable("shadowveil.message.command.unknown_morph", form));
			return 0;
		}
		ShadowManager.applyMorph(player, morph);
		return 1;
	}

	private static int stamina(ServerCommandSource source, float value) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ShadowManager.setStamina(player, value);
		source.sendFeedback(() -> Text.translatable("shadowveil.message.command.stamina", (int) value).formatted(Formatting.AQUA), false);
		return 1;
	}

	private static int auto(ServerCommandSource source, String enabled) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		Boolean value = parseBoolean(enabled);
		if (value == null) {
			source.sendError(Text.translatable("shadowveil.message.command.unknown_morph", enabled));
			return 0;
		}
		ShadowManager.setAutoDive(player, value);
		source.sendFeedback(() -> Text.translatable(
			"shadowveil.message.command.auto",
			Text.translatable(value ? "shadowveil.message.command.auto_on" : "shadowveil.message.command.auto_off")
		).formatted(Formatting.AQUA), false);
		return 1;
	}

	private static int essence(ServerCommandSource source, float value) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ShadowManager.setEssence(player, value);
		source.sendFeedback(() -> Text.translatable("shadowveil.message.command.essence", (int) value).formatted(Formatting.DARK_PURPLE), false);
		return 1;
	}

	private static int upgrade(ServerCommandSource source, int skill) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		if (ShadowManager.upgradeSkill(player, skill)) {
			source.sendFeedback(() -> Text.translatable(
				"shadowveil.message.command.upgraded",
				Text.translatable(ShadowSkills.getTranslationKey(skill)),
				ShadowVeilState.getSkillLevel(player, skill)
			).formatted(Formatting.DARK_PURPLE), false);
			return 1;
		}
		source.sendError(Text.translatable("shadowveil.message.skill_upgrade_failed"));
		return 0;
	}

	private static int orb(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ShadowOrbs.spawnOrbAt(player.getServerWorld(), player.getX(), player.getY() + 0.5, player.getZ());
		source.sendFeedback(() -> Text.translatable("shadowveil.message.command.orb_spawned").formatted(Formatting.DARK_PURPLE), false);
		return 1;
	}

	private static int absorb(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		int absorbed = ShadowOrbs.tryAbsorb(player);
		if (absorbed <= 0) {
			source.sendError(Text.translatable("shadowveil.message.no_orbs_nearby"));
			return 0;
		}
		return absorbed;
	}

	private static int orbItem(ServerCommandSource source) {
		ServerPlayerEntity player = source.getPlayer();
		if (player == null) {
			return notPlayer(source);
		}
		ItemStack stack = new ItemStack(ShadowVeil.SHADOW_ORB_ITEM);
		if (!player.getInventory().insertStack(stack)) {
			player.dropItem(stack, false);
		}
		source.sendFeedback(() -> Text.translatable("shadowveil.message.command.orb_item").formatted(Formatting.DARK_PURPLE), false);
		return 1;
	}

	private static Boolean parseBoolean(String raw) {
		return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
			case "on", "true", "yes", "enable", "enabled", "1" -> Boolean.TRUE;
			case "off", "false", "no", "disable", "disabled", "0" -> Boolean.FALSE;
			default -> null;
		};
	}

	private static void feedback(ServerCommandSource source, String key, Formatting formatting) {
		source.sendFeedback(() -> Text.translatable(key).formatted(formatting), false);
	}

	private static int notPlayer(ServerCommandSource source) {
		source.sendError(Text.translatable("shadowveil.message.command.player_only"));
		return 0;
	}
}
