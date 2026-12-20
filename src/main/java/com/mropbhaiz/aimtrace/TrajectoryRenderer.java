package com.mropbhaiz.aimtrace;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Draws the prediction with vanilla line rendering. Client only.
 *
 * NOTE: Minecraft's render API changed a lot in 1.21.x. If something here does not compile,
 * only this file needs adjusting (see README.md "If it does not compile").
 */
public final class TrajectoryRenderer {
	private TrajectoryRenderer() {
	}

	public static void render(WorldRenderContext context) {
		AimConfig cfg = AimConfig.get();
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (!cfg.enabled || player == null || mc.level == null) {
			return;
		}

		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		TrajectorySimulator.Result r = TrajectorySimulator.simulate(mc, player, pt);
		if (r == null) {
			return;
		}

		PoseStack matrices = context.matrices();
		MultiBufferSource consumers = context.consumers();
		Vec3 cam = mc.gameRenderer.getMainCamera().position();
		VertexConsumer vc = consumers.getBuffer(RenderTypes.lines());
		PoseStack.Pose pose = matrices.last();

		int rgb = switch (r.kind()) {
			case BLOCK -> cfg.rgb(cfg.blockColor);
			case MOB -> cfg.rgb(cfg.mobColor);
			case PLAYER -> cfg.rgb(cfg.playerColor);
			default -> cfg.rgb(cfg.missColor);
		};
		int alpha = cfg.opacity * 255 / 100;
		int argb = (alpha << 24) | rgb;                                   // target outline / marker
		int lineRgb = cfg.lineMode == 1 ? cfg.rgb(cfg.fixedColor) : rgb;
		int lineArgb = (alpha << 24) | lineRgb;                           // flight line
		float w = cfg.lineWidth;

		// the flight path
		// Visual only: start of the line is moved to the hand (and lifted a bit) so it is easy to see,
		// then blends back to the exact physical path. The end / hit point is never moved.
		List<Vec3> pts = r.points();
		Vec3 off = Vec3.ZERO;
		if (cfg.handLine) {
			float yaw = player.getViewYRot(pt);
			double side = player.getMainArm() == HumanoidArm.LEFT ? -1.0 : 1.0;
			off = new Vec3(-Math.cos(Math.toRadians(yaw)) * 0.22 * side, -0.18, -Math.sin(Math.toRadians(yaw)) * 0.22 * side);
		}
		off = off.add(0, cfg.lineLiftCm / 100.0, 0);
		int n = pts.size();
		double fade = Math.max(1, Math.min(12, n - 1));
		for (int i = 0; i + 1 < n; i++) {
			double w0 = Math.max(0.0, 1.0 - i / fade);
			double w1 = Math.max(0.0, 1.0 - (i + 1) / fade);
			Vec3 a = pts.get(i).add(off.scale(w0));
			Vec3 b = pts.get(i + 1).add(off.scale(w1));
			line(vc, pose, a.subtract(cam), b.subtract(cam), lineArgb, w);
		}

		// target / landing outline
		if (cfg.outlineTargets) {
			if (r.entity() != null) {
				box(vc, pose, r.entity().getBoundingBox().move(-cam.x, -cam.y, -cam.z), argb, w);
			} else if (r.blockPos() != null) {
				BlockPos bp = r.blockPos();
				box(vc, pose, new AABB(bp).move(-cam.x, -cam.y, -cam.z), argb, w);
			}
		}
		if (cfg.showLandingMarker && r.hitPos() != null) {
			Vec3 h = r.hitPos().subtract(cam);
			double s = 0.12;
			box(vc, pose, new AABB(h.x - s, h.y - s, h.z - s, h.x + s, h.y + s, h.z + s), argb, w);
		}
	}

	private static void box(VertexConsumer vc, PoseStack.Pose pose, AABB b, int argb, float w) {
		double x0 = b.minX, y0 = b.minY, z0 = b.minZ, x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;
		// bottom
		line(vc, pose, new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), argb, w);
		line(vc, pose, new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), argb, w);
		line(vc, pose, new Vec3(x1, y0, z1), new Vec3(x0, y0, z1), argb, w);
		line(vc, pose, new Vec3(x0, y0, z1), new Vec3(x0, y0, z0), argb, w);
		// top
		line(vc, pose, new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), argb, w);
		line(vc, pose, new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), argb, w);
		line(vc, pose, new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), argb, w);
		line(vc, pose, new Vec3(x0, y1, z1), new Vec3(x0, y1, z0), argb, w);
		// pillars
		line(vc, pose, new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), argb, w);
		line(vc, pose, new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), argb, w);
		line(vc, pose, new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), argb, w);
		line(vc, pose, new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), argb, w);
	}

	private static void line(VertexConsumer vc, PoseStack.Pose pose, Vec3 a, Vec3 b, int argb, float w) {
		Vec3 n = b.subtract(a);
		double len = n.length();
		if (len < 1.0E-6) {
			return;
		}
		n = n.scale(1.0 / len);
		vc.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(argb)
				.setNormal(pose, (float) n.x, (float) n.y, (float) n.z).setLineWidth(w);
		vc.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(argb)
				.setNormal(pose, (float) n.x, (float) n.y, (float) n.z).setLineWidth(w);
	}
}
