package com.nekotopup.shadowveil.client;

import com.nekotopup.shadowveil.MorphType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EndermanEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.EntityModelLoader;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.model.SpiderEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders the shadow morph forms (shadow humanoid, bat, spider, enderman) in place of the
 * vanilla player model. All models are tinted dark purple and rendered emissive so they stay
 * visible inside the pitch black shadow layer.
 */
public final class ShadowMorphRenderer {
	private static final int SHADOW_TINT = 0xFF8A7AB8;
	private static final int PLAYER_TINT = 0xFF322647;
	private static final Identifier BAT_TEXTURE = Identifier.ofVanilla("textures/entity/bat.png");
	private static final Identifier SPIDER_TEXTURE = Identifier.ofVanilla("textures/entity/spider/spider.png");
	private static final Identifier ENDERMAN_TEXTURE = Identifier.ofVanilla("textures/entity/enderman/enderman.png");

	private static PlayerEntityModel<AbstractClientPlayerEntity> wideModel;
	private static PlayerEntityModel<AbstractClientPlayerEntity> slimModel;
	private static EndermanEntityModel<AbstractClientPlayerEntity> endermanModel;
	private static SpiderEntityModel<AbstractClientPlayerEntity> spiderModel;
	private static ModelPart batRoot;

	private ShadowMorphRenderer() {
	}

	private static void ensureModels(MinecraftClient client) {
		if (wideModel != null) {
			return;
		}
		EntityModelLoader loader = client.getEntityModelLoader();
		wideModel = new PlayerEntityModel<>(loader.getModelPart(EntityModelLayers.PLAYER), false);
		slimModel = new PlayerEntityModel<>(loader.getModelPart(EntityModelLayers.PLAYER_SLIM), true);
		endermanModel = new EndermanEntityModel<>(loader.getModelPart(EntityModelLayers.ENDERMAN));
		spiderModel = new SpiderEntityModel<>(loader.getModelPart(EntityModelLayers.SPIDER));
		batRoot = loader.getModelPart(EntityModelLayers.BAT);
	}

	public static float getScale(MorphType morph) {
		return switch (morph) {
			case BAT -> 1.2F;
			case SPIDER -> 0.6F;
			case ENDERMAN -> 0.55F;
			default -> 0.9375F;
		};
	}

	public static void render(
		MinecraftClient client,
		AbstractClientPlayerEntity player,
		MorphType morph,
		float tickDelta,
		MatrixStack matrices,
		VertexConsumerProvider vertexConsumers
	) {
		ensureModels(client);
		matrices.push();
		float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, player.prevBodyYaw, player.bodyYaw);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - bodyYaw));
		matrices.scale(-1.0F, -1.0F, 1.0F);
		float scale = getScale(morph);
		matrices.scale(scale, scale, scale);
		matrices.translate(0.0F, -1.501F, 0.0F);

		float limbAngle = player.limbAnimator.getPos(tickDelta);
		float limbDistance = MathHelper.clamp(player.limbAnimator.getSpeed(tickDelta), 0.0F, 1.0F);
		float age = (float) player.age + tickDelta;
		float headYaw = MathHelper.lerpAngleDegrees(tickDelta, player.prevHeadYaw, player.headYaw) - bodyYaw;
		float headPitch = MathHelper.lerp(tickDelta, player.prevPitch, player.getPitch());
		int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;

		switch (morph) {
			case BAT -> renderBat(matrices, vertexConsumers, age, headYaw, headPitch, light);
			case SPIDER -> {
				spiderModel.setAngles(player, limbAngle, limbDistance, age, headYaw, headPitch);
				spiderModel.render(
					matrices,
					vertexConsumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(SPIDER_TEXTURE)),
					light,
					OverlayTexture.DEFAULT_UV,
					SHADOW_TINT
				);
			}
			case ENDERMAN -> {
				endermanModel.handSwingProgress = player.getHandSwingProgress(tickDelta);
				endermanModel.sneaking = false;
				endermanModel.setAngles(player, limbAngle, limbDistance, age, headYaw, headPitch);
				endermanModel.render(
					matrices,
					vertexConsumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(ENDERMAN_TEXTURE)),
					light,
					OverlayTexture.DEFAULT_UV,
					SHADOW_TINT
				);
			}
			default -> {
				PlayerEntityModel<AbstractClientPlayerEntity> model =
					player.getSkinTextures().model() == SkinTextures.Model.SLIM ? slimModel : wideModel;
				model.handSwingProgress = player.getHandSwingProgress(tickDelta);
				model.sneaking = player.isInSneakingPose();
				model.setAngles(player, limbAngle, limbDistance, age, headYaw, headPitch);
				model.render(
					matrices,
					vertexConsumers.getBuffer(RenderLayer.getEntityTranslucent(player.getSkinTextures().texture())),
					light,
					OverlayTexture.DEFAULT_UV,
					PLAYER_TINT
				);
			}
		}
		matrices.pop();
	}

	private static void renderBat(
		MatrixStack matrices,
		VertexConsumerProvider vertexConsumers,
		float age,
		float headYaw,
		float headPitch,
		int light
	) {
		ModelPart body = batRoot.getChild(EntityModelPartNames.BODY);
		ModelPart head = batRoot.getChild(EntityModelPartNames.HEAD);
		ModelPart rightWing = body.getChild(EntityModelPartNames.RIGHT_WING);
		ModelPart leftWing = body.getChild(EntityModelPartNames.LEFT_WING);
		ModelPart rightWingTip = rightWing.getChild(EntityModelPartNames.RIGHT_WING_TIP);
		ModelPart leftWingTip = leftWing.getChild(EntityModelPartNames.LEFT_WING_TIP);

		batRoot.traverse().forEach(ModelPart::resetTransform);
		float flap = MathHelper.cos(age * 0.9F) * 0.6F;
		body.pitch = 0.7F;
		body.pivotY = 19.0F;
		head.pivotY = 19.0F;
		head.yaw = headYaw * (float) (Math.PI / 180.0);
		head.pitch = headPitch * (float) (Math.PI / 180.0);
		rightWing.roll = flap;
		leftWing.roll = -flap;
		rightWingTip.roll = flap * 0.9F;
		leftWingTip.roll = -flap * 0.9F;

		batRoot.render(
			matrices,
			vertexConsumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(BAT_TEXTURE)),
			light,
			OverlayTexture.DEFAULT_UV,
			SHADOW_TINT
		);
	}
}
