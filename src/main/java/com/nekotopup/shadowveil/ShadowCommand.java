package com.nekotopup.shadowveil;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
				.then(CommandManager.argument("value", FloatArgumentType.floatArg(0.0F, ShadowVeilState.MAX_STAMINA))
					.executes(context -> stamina(context.getSource(), FloatArgumentType.getFloat(context, "value")))))
			.then(CommandManager.literal("auto")
				.then(CommandManager.argument("enabled", StringArgumentType.word())
					.executes(context -> auto(context.getSource(), StringArgumentType.getString(context, "enabled")))))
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
			Text.translatable(value.getBoolean() ? "shadowveil.message.command.auto_on" : "shadowveil.message.command.auto_off")
		).formatted(Formatting.AQUA), false);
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
