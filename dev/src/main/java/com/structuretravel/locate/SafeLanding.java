package com.structuretravel.locate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Optional;

/*
 * 2026-12-28 cursor edit: 落点优先地表/露天，避免卡进哨站等结构内部空隙
 */
public final class SafeLanding {
	private static final int SPIRAL_RADIUS = 6;
	private static final int OPEN_AIR_RANGE = 64;
	private static final int MIN_HEADROOM = 3;

	private SafeLanding() {
	}

	public static Optional<BlockPos> find(ServerLevel level, BlockPos rough) {
		level.getChunk(rough);

		// 1) 优先：heightmap 地表/屋顶，且能看见天空（掠夺者前哨站等）
		Optional<BlockPos> skySurface = findOnHeightmap(level, rough, true);
		if (skySurface.isPresent()) {
			return skySurface;
		}

		// 2) heightmap 地表/屋顶（下界等看不到天）
		Optional<BlockPos> surface = findOnHeightmap(level, rough, false);
		if (surface.isPresent()) {
			return surface;
		}

		// 3) 非地表结构（古城等）：找尽量开阔的空隙，优先向上露头
		Optional<BlockPos> open = findOpenAir(level, rough);
		if (open.isPresent()) {
			return open;
		}

		// 4) 兜底：本列 heightmap
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, rough.getX(), rough.getZ());
		y = Math.max(level.getMinY() + 1, Math.min(y, level.getMaxY() - 2));
		return Optional.of(new BlockPos(rough.getX(), y, rough.getZ()));
	}

	public static boolean teleport(ServerPlayer player, ServerLevel level, BlockPos rough) {
		Optional<BlockPos> landing = find(level, rough);
		if (landing.isEmpty()) {
			return false;
		}
		BlockPos pos = landing.get();
		player.teleportTo(
				level,
				pos.getX() + 0.5,
				pos.getY(),
				pos.getZ() + 0.5,
				java.util.Set.of(),
				player.getYRot(),
				player.getXRot(),
				false
		);
		// 若仍卡方块内，向上挪几格到开阔处
		if (player.isInWall()) {
			nudgeOutOfWalls(player, level);
		}
		return true;
	}

	private static void nudgeOutOfWalls(ServerPlayer player, ServerLevel level) {
		BlockPos.MutableBlockPos cursor = player.blockPosition().mutable();
		for (int i = 0; i < 16; i++) {
			cursor.move(0, 1, 0);
			if (isStandable(level, cursor) && hasHeadroom(level, cursor, MIN_HEADROOM)) {
				player.teleportTo(
						level,
						cursor.getX() + 0.5,
						cursor.getY(),
						cursor.getZ() + 0.5,
						java.util.Set.of(),
						player.getYRot(),
						player.getXRot(),
						false
				);
				if (!player.isInWall()) {
					return;
				}
			}
		}
	}

	private static Optional<BlockPos> findOnHeightmap(ServerLevel level, BlockPos rough, boolean requireSky) {
		boolean isNether = level.dimension() == Level.NETHER;
		if (requireSky && isNether) {
			return Optional.empty();
		}

		BlockPos best = null;
		int bestScore = Integer.MIN_VALUE;

		for (int radius = 0; radius <= SPIRAL_RADIUS; radius++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
						continue;
					}
					int x = rough.getX() + dx;
					int z = rough.getZ() + dz;
					level.getChunk(new BlockPos(x, rough.getY(), z));

					int feetY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
					Optional<BlockPos> candidate = validatedFeet(level, x, feetY, z, requireSky);
					if (candidate.isEmpty()) {
						feetY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
						candidate = validatedFeet(level, x, feetY, z, requireSky);
					}
					if (candidate.isEmpty()) {
						continue;
					}

					BlockPos pos = candidate.get();
					int score = scoreSurface(level, pos, dx, dz);
					if (score > bestScore) {
						bestScore = score;
						best = pos;
					}
				}
			}
			if (best != null && radius >= 2) {
				// 内圈已有不错落点就早停，避免无谓扫太远
				break;
			}
		}
		return Optional.ofNullable(best);
	}

	private static Optional<BlockPos> findOpenAir(ServerLevel level, BlockPos rough) {
		BlockPos best = null;
		int bestScore = Integer.MIN_VALUE;
		int min = level.getMinY() + 1;
		int max = level.getMaxY() - 2;

		for (int radius = 0; radius <= SPIRAL_RADIUS; radius++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (radius > 0 && Math.abs(dx) != radius && Math.abs(dz) != radius) {
						continue;
					}
					int x = rough.getX() + dx;
					int z = rough.getZ() + dz;
					level.getChunk(new BlockPos(x, rough.getY(), z));

					// 先向上找开阔处（更容易出结构顶），再向下
					int base = Math.max(min, Math.min(rough.getY(), max));
					for (int dy = 0; dy <= OPEN_AIR_RANGE; dy++) {
						for (int sign : new int[]{1, -1}) {
							if (dy == 0 && sign < 0) {
								continue;
							}
							int feetY = base + dy * sign;
							Optional<BlockPos> candidate = validatedFeet(level, x, feetY, z, false);
							if (candidate.isEmpty()) {
								continue;
							}
							BlockPos pos = candidate.get();
							int score = scoreOpenAir(level, pos, dx, dz);
							if (score > bestScore) {
								bestScore = score;
								best = pos;
							}
						}
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static Optional<BlockPos> validatedFeet(ServerLevel level, int x, int feetY, int z, boolean requireSky) {
		if (!isStandable(level, new BlockPos(x, feetY, z))) {
			return Optional.empty();
		}
		BlockPos feet = new BlockPos(x, feetY, z);
		if (!hasHeadroom(level, feet, MIN_HEADROOM)) {
			return Optional.empty();
		}
		if (requireSky && !level.canSeeSky(feet)) {
			return Optional.empty();
		}
		// 拒绝四面都是实心墙的「棺材空隙」
		if (isTightPocket(level, feet)) {
			return Optional.empty();
		}
		return Optional.of(feet);
	}

	private static boolean isStandable(ServerLevel level, BlockPos feet) {
		int min = level.getMinY() + 1;
		int max = level.getMaxY() - 2;
		if (feet.getY() < min || feet.getY() > max) {
			return false;
		}
		BlockPos head = feet.above();
		BlockPos ground = feet.below();
		if (ground.getY() < level.getMinY()) {
			return false;
		}

		BlockState groundState = level.getBlockState(ground);
		BlockState feetState = level.getBlockState(feet);
		BlockState headState = level.getBlockState(head);

		VoxelShape groundShape = groundState.getCollisionShape(level, ground);
		if (groundShape.isEmpty()) {
			return false;
		}
		if (!feetState.getCollisionShape(level, feet).isEmpty()) {
			return false;
		}
		if (!headState.getCollisionShape(level, head).isEmpty()) {
			return false;
		}
		if (feetState.getFluidState().is(FluidTags.LAVA) || groundState.getFluidState().is(FluidTags.LAVA)) {
			return false;
		}
		if (feetState.getFluidState().is(FluidTags.WATER) && !level.dimensionType().hasCeiling()) {
			// 主世界/末地：尽量别直接站水里当「地表」；下界无此限制（少见）
			return false;
		}
		return true;
	}

	private static boolean hasHeadroom(ServerLevel level, BlockPos feet, int blocks) {
		for (int i = 0; i < blocks; i++) {
			BlockPos p = feet.above(i);
			if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private static boolean isTightPocket(ServerLevel level, BlockPos feet) {
		int solidSides = 0;
		BlockPos[] sides = {
				feet.north(), feet.south(), feet.west(), feet.east()
		};
		for (BlockPos side : sides) {
			if (!level.getBlockState(side).getCollisionShape(level, side).isEmpty()) {
				solidSides++;
			}
		}
		// 四周围至少 3 面是墙 → 视为结构内部缝隙
		return solidSides >= 3;
	}

	private static int scoreSurface(ServerLevel level, BlockPos feet, int dx, int dz) {
		int score = 1000;
		score -= (Math.abs(dx) + Math.abs(dz)) * 10;
		if (level.canSeeSky(feet)) {
			score += 500;
		}
		score += countAirAbove(level, feet, 8) * 20;
		if (!isTightPocket(level, feet)) {
			score += 100;
		}
		return score;
	}

	private static int scoreOpenAir(ServerLevel level, BlockPos feet, int dx, int dz) {
		int score = countAirAbove(level, feet, 12) * 30;
		score -= (Math.abs(dx) + Math.abs(dz)) * 5;
		if (level.canSeeSky(feet)) {
			score += 800;
		}
		// 越高越偏向「爬出结构」
		score += feet.getY();
		if (!isTightPocket(level, feet)) {
			score += 150;
		}
		return score;
	}

	private static int countAirAbove(ServerLevel level, BlockPos feet, int max) {
		int count = 0;
		for (int i = 0; i < max; i++) {
			BlockPos p = feet.above(i);
			if (level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
				count++;
			} else {
				break;
			}
		}
		return count;
	}
}
