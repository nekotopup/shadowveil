package com.nekotopup.shadowveil.item;

import com.nekotopup.shadowveil.ShadowMechanics;
import com.nekotopup.shadowveil.ShadowVeilState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Shadow Orb: right click to absorb nearby black shadow orbs (same as pressing V on the surface).
 */
public final class ShadowOrbItem extends Item {
	public ShadowOrbItem(Item.Settings settings) {
		super(settings);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		ItemStack stack = user.getStackInHand(hand);
		if (ShadowVeilState.isShadowed(user)) {
			return TypedActionResult.pass(stack);
		}
		if (user instanceof ServerPlayerEntity serverPlayer) {
			int absorbed = ShadowMechanics.absorbNearby(serverPlayer);
			if (absorbed <= 0) {
				serverPlayer.sendMessage(Text.translatable("shadowveil.message.no_orbs_nearby").formatted(Formatting.GRAY), true);
				if (!ShadowMechanics.hasOrbNear(serverPlayer)) {
					return TypedActionResult.fail(stack);
				}
			}
			return TypedActionResult.success(stack);
		}
		return TypedActionResult.success(stack);
	}
}
