package com.mropbhaiz.aimtrace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure client-side projectile prediction (vanilla physics). Nothing here talks to the server.
 */
public final class TrajectorySimulator {
	public enum HitKind {NONE, BLOCK, MOB, PLAYER}

	public record Result(List<Vec3> points, HitKind kind, Vec3 hitPos, BlockPos blockPos, Entity entity) {
	}

	/** speed = launch speed, gravity per tick, drag per tick (air / water), pitchOffset in degrees. */
	private record Params(double speed, double gravity, double drag, double waterDrag, float pitchOffset) {
	}

	private static final int MAX_STEPS = 400;

	private TrajectorySimulator() {
	}

	private static Params paramsFor(LocalPlayer p) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack s = p.getItemInHand(hand);
			if (s.isEmpty()) {
				continue;
			}
			boolean drawing = p.isUsingItem() && p.getUsedItemHand() == hand;

			// Bow: only while the string is being drawn (hold right click)
			if (s.is(Items.BOW)) {
				if (!AimConfig.get().showBow || !drawing) {
					continue;
				}
				float f = p.getTicksUsingItem() / 20.0F;
				f = (f * f + f * 2.0F) / 3.0F;
				double power = Math.min(1.0F, f);
				if (power < 0.1) {
					return null; // vanilla does not fire below 0.1
				}
				return new Params(power * 3.0, 0.05, 0.99, 0.6, 0);
			}
			// Trident: only while charging, and only once it can actually be thrown (10 ticks)
			if (s.is(Items.TRIDENT)) {
				if (!AimConfig.get().showTrident || !drawing || p.getTicksUsingItem() < 10) {
					continue;
				}
				return new Params(2.5, 0.05, 0.99, 0.99, 0);
			}
			// Crossbow: only when loaded
			if (s.is(Items.CROSSBOW)) {
				if (AimConfig.get().showCrossbow && CrossbowItem.isCharged(s)) {
					return new Params(3.15, 0.05, 0.99, 0.6, 0);
				}
				continue;
			}
			// Instant throwables: shown while held, no charging needed
			AimConfig c = AimConfig.get();
			if (s.is(Items.ENDER_PEARL)) {
				if (c.showPearl) {
					return new Params(1.5, 0.03, 0.99, 0.8, 0);
				}
				continue;
			}
			if (s.is(Items.SNOWBALL) || s.is(Items.EGG)) {
				if (c.showSnowEgg) {
					return new Params(1.5, 0.03, 0.99, 0.8, 0);
				}
				continue;
			}
			if ((s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION)) && c.showPotion) {
				return new Params(0.5, 0.05, 0.99, 0.8, -20F);
			}
			if (s.is(Items.EXPERIENCE_BOTTLE) && c.showXp) {
				return new Params(0.7, 0.07, 0.99, 0.8, -20F);
			}
		}
		return null;
	}

	/** @return prediction, or null when the player holds nothing that can be thrown / shot. */
	public static Result simulate(Minecraft mc, LocalPlayer p, float pt) {
		Params prm = paramsFor(p);
		Level level = mc.level;
		if (prm == null || level == null) {
			return null;
		}

		// launch direction (same maths as vanilla shootFromRotation)
		float yaw = p.getViewYRot(pt);
		float pitch = p.getViewXRot(pt);
		double rx = -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
		double ry = -Math.sin(Math.toRadians(pitch + prm.pitchOffset));
		double rz = Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
		Vec3 vel = new Vec3(rx, ry, rz).normalize().scale(prm.speed);

		// projectile inherits the shooter's motion (vertical only when airborne)
		Vec3 m = p.getDeltaMovement();
		vel = vel.add(m.x, p.onGround() ? 0.0 : m.y, m.z);

		Vec3 pos = p.getEyePosition(pt).subtract(0, 0.1, 0);

		List<Vec3> pts = new ArrayList<>();
		pts.add(pos);

		for (int i = 0; i < MAX_STEPS; i++) {
			Vec3 next = pos.add(vel);

			// 1) blocks
			BlockHitResult bhr = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
			boolean blockHit = bhr.getType() != HitResult.Type.MISS;
			Vec3 end = blockHit ? bhr.getLocation() : next;

			// 2) entities along the segment
			Entity bestEntity = null;
			Vec3 bestPoint = null;
			double bestDist = Double.MAX_VALUE;
			AABB sweep = new AABB(pos, end).inflate(1.0);
			for (Entity e : level.getEntities(p, sweep, ent -> !ent.isSpectator() && ent.isAlive() && ent.isPickable())) {
				AABB box = e.getBoundingBox().inflate(0.3);
				Optional<Vec3> hit = box.clip(pos, end);
				if (hit.isPresent()) {
					double d = pos.distanceToSqr(hit.get());
					if (d < bestDist) {
						bestDist = d;
						bestEntity = e;
						bestPoint = hit.get();
					}
				} else if (box.contains(pos)) {
					bestEntity = e;
					bestPoint = pos;
					bestDist = 0;
				}
			}

			if (bestEntity != null) {
				pts.add(bestPoint);
				HitKind k = bestEntity instanceof Player ? HitKind.PLAYER : HitKind.MOB;
				return new Result(pts, k, bestPoint, null, bestEntity);
			}
			if (blockHit) {
				pts.add(end);
				return new Result(pts, HitKind.BLOCK, end, bhr.getBlockPos(), null);
			}

			pts.add(next);
			pos = next;

			boolean inWater = level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
			vel = vel.scale(inWater ? prm.waterDrag : prm.drag).subtract(0, prm.gravity, 0);

			if (pos.y < level.getMinY() - 32) {
				break;
			}
		}
		return new Result(pts, HitKind.NONE, null, null, null);
	}
}
