package com.nekotopup.shadowveil;

import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/**
 * Computes the "surface step" the player is considered to be standing on: the highest solid block
 * top (leaves ignored) at or below a given height. When the shadow walks onto a block that is one
 * block higher, this returns the new higher step, so the shadow rises with it.
 */
public final class ShadowSurface {
	/** Maximum surface change per tick while walking in the shadow form. */
	public static final double MAX_STEP_PER_TICK = 1.0;

	private ShadowSurface() {
	}

	/**
	 * @param world world
	 * @param x     block x
	 * @param z     block z
	 * @param fromY highest Y to consider. Scanning starts at {@code floor(fromY) + 1} going down,
	 *              so blocks whose top is at {@code fromY} or below are found.
	 * @return the exact top Y of the highest non-leaf solid block at or below {@code fromY}, or
	 *         {@code fromY} when none is found
	 */
	public static double topSurface(World world, int x, int z, double fromY) {
		if (!world.isChunkLoaded(x >> 4, z >> 4)) {
			return fromY;
		}
		int startY = (int) Math.floor(fromY) + 1;
		BlockPos.Mutable pos = new BlockPos.Mutable();
		int minY = world.getBottomY();
		for (int y = startY; y >= minY; y--) {
			pos.set(x, y, z);
			BlockState state = world.getBlockState(pos);
			if (state.isAir() || state.isIn(BlockTags.LEAVES)) {
				continue;
			}
			if (!state.getFluidState().isEmpty()) {
				continue;
			}
			VoxelShape shape = state.getCollisionShape(world, pos);
			if (shape.isEmpty()) {
				continue;
			}
			double top = shape.getMax(Direction.Axis.Y);
			if (top <= 0.0) {
				continue;
			}
			return (double) y + top;
		}
		return fromY;
	}

	/**
	 * Called while the shadow is active at (x, z): looks for the surface step under the current
	 * column starting half a block above the current step (so a block one block higher is found)
	 * and limits how fast the step may change per tick.
	 */
	public static double nextSurface(World world, double x, double z, double currentSurfaceY) {
		double found = topSurface(world, (int) Math.floor(x), (int) Math.floor(z), currentSurfaceY + 0.5);
		if (found > currentSurfaceY + MAX_STEP_PER_TICK) {
			return currentSurfaceY + MAX_STEP_PER_TICK;
		}
		if (found < currentSurfaceY - MAX_STEP_PER_TICK) {
			return currentSurfaceY - MAX_STEP_PER_TICK;
		}
		return found;
	}
}
