package com.nekotopup.shadowveil;

import com.nekotopup.shadowveil.item.ShadowOrbItem;
import com.nekotopup.shadowveil.net.ShadowActionC2SPayload;
import com.nekotopup.shadowveil.net.ShadowEssencePayload;
import com.nekotopup.shadowveil.net.ShadowOrbDataPayload;
import com.nekotopup.shadowveil.net.ShadowSkillActionC2SPayload;
import com.nekotopup.shadowveil.net.ShadowSyncS2CPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;

public final class ShadowVeil implements ModInitializer {
	public static final String MOD_ID = "shadowveil";
	public static final Item SHADOW_ORB_ITEM = new ShadowOrbItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE));

	@Override
	public void onInitialize() {
		Registry.register(Registries.ITEM, Identifier.of(MOD_ID, "shadow_orb"), SHADOW_ORB_ITEM);

		PayloadTypeRegistry.playC2S().register(ShadowActionC2SPayload.ID, ShadowActionC2SPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ShadowSkillActionC2SPayload.ID, ShadowSkillActionC2SPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShadowSyncS2CPayload.ID, ShadowSyncS2CPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShadowEssencePayload.ID, ShadowEssencePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ShadowOrbDataPayload.ID, ShadowOrbDataPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ShadowActionC2SPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			context.server().execute(() -> ShadowManager.handleAction(player, payload));
		});
		ServerPlayNetworking.registerGlobalReceiver(ShadowSkillActionC2SPayload.ID, (payload, context) -> {
			ServerPlayerEntity player = context.player();
			context.server().execute(() -> ShadowManager.handleSkillAction(player, payload));
		});

		ServerTickEvents.END_SERVER_TICK.register(ShadowManager::tick);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(ShadowManager::allowDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(ShadowManager::afterDeath);
		ServerPlayerEvents.JOIN.register(ShadowManager::onJoin);
		ServerPlayerEvents.LEAVE.register(ShadowManager::onLeave);
		ServerPlayerEvents.AFTER_RESPAWN.register(ShadowManager::afterRespawn);
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> ShadowManager.copySkillData(oldPlayer, newPlayer));
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ShadowCommand.register(dispatcher));

		// A shadow has no physical body: interactions with the world are disabled while shadowed.
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
			ShadowVeilState.isShadowed(player) ? ActionResult.FAIL : ActionResult.PASS);
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
			ShadowVeilState.isShadowed(player) ? ActionResult.FAIL : ActionResult.PASS);
		UseItemCallback.EVENT.register((player, world, hand) ->
			ShadowVeilState.isShadowed(player)
				? TypedActionResult.fail(player.getStackInHand(hand))
				: TypedActionResult.pass(player.getStackInHand(hand)));
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			ShadowVeilState.isShadowed(player) ? ActionResult.FAIL : ActionResult.PASS);
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			ShadowVeilState.isShadowed(player) ? ActionResult.FAIL : ActionResult.PASS);
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
			!ShadowVeilState.isShadowed(player));
	}
}
