package io.github.callmeiang.megaanim.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Rayos y haces de energía: cintas de cara a la cámara, con el centro blanco y un halo de color. Los rayos cambian de
 * forma cada dos ticks; los haces son rectos.
 */
final class EnergyBolts {

	private static final int RESHAPE_TICKS = 2;
	/** El halo va un poco detrás del centro, para que no lo tape. */
	private static final double HALO_BEHIND = 0.03;

	private final List<Bolt> bolts = new ArrayList<>();

	/** Rayo quebrado entre dos puntos, que pueden moverse. */
	void bolt(Supplier<Vec3> from, Supplier<Vec3> to, float width, int ticks, float[] color, RandomSource random) {
		bolts.add(new Bolt(from, to, width, ticks, color, 0.16F, random.nextInt()));
	}

	/** Haz recto entre dos puntos, que pueden moverse. */
	void beam(Supplier<Vec3> from, Supplier<Vec3> to, float width, int ticks, float[] color) {
		bolts.add(new Bolt(from, to, width, ticks, color, 0.0F, 0));
	}

	void tick() {
		for (Iterator<Bolt> it = bolts.iterator(); it.hasNext(); ) {
			Bolt bolt = it.next();
			if (++bolt.age >= bolt.ticks) {
				it.remove();
			}
		}
	}

	boolean isEmpty() {
		return bolts.isEmpty();
	}

	/** @param matrices con el origen en la cámara */
	void render(PoseStack matrices, VertexConsumer buffer, Vec3 camera, float partialTick) {
		for (Bolt bolt : bolts) {
			bolt.render(matrices.last(), buffer, camera, partialTick);
		}
	}

	private static final class Bolt {
		private final Supplier<Vec3> from;
		private final Supplier<Vec3> to;
		private final float width;
		private final int ticks;
		private final float[] color;
		/** Cuánto se aparta de la recta, respecto a su largo; 0 en los haces. */
		private final float jag;
		private final int seed;
		private int age;

		private Bolt(Supplier<Vec3> from, Supplier<Vec3> to, float width, int ticks, float[] color, float jag, int seed) {
			this.from = from;
			this.to = to;
			this.width = width;
			this.ticks = ticks;
			this.color = color;
			this.jag = jag;
			this.seed = seed;
		}

		private void render(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float partialTick) {
			Vec3 start = from.get().subtract(camera);
			Vec3 end = to.get().subtract(camera);
			double length = start.distanceTo(end);
			if (length < 0.05) {
				return;
			}
			float left = 1.0F - Mth.clamp((age + partialTick) / ticks, 0.0F, 1.0F);
			float now = width * Math.min(1.0F, left * 2.0F); // se adelgaza al apagarse
			Vec3[] points = points(start, end, length);
			for (int i = 0; i + 1 < points.length; i++) {
				ribbon(pose, buffer, points[i], points[i + 1], now * 0.5F, 0.0, MegaColors.WHITE, 1.0F);
				ribbon(pose, buffer, points[i], points[i + 1], now * 1.6F, HALO_BEHIND, color, 0.55F);
			}
		}

		private Vec3[] points(Vec3 start, Vec3 end, double length) {
			int pieces = jag == 0.0F ? 1 : Mth.clamp((int) (length * 2.5), 4, 14);
			RandomSource random = RandomSource.create(seed + age / RESHAPE_TICKS * 7919L);
			Vec3[] points = new Vec3[pieces + 1];
			for (int i = 0; i <= pieces; i++) {
				double along = (double) i / pieces;
				double spread = i == 0 || i == pieces ? 0.0 : Math.min(length, 5.0) * jag;
				points[i] = start.lerp(end, along).add((random.nextDouble() - 0.5) * spread,
						(random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread);
			}
			return points;
		}
	}

	/** Cinta entre dos puntos relativos a la cámara, siempre de cara a ella. @param behind cuánto va por detrás de esos puntos */
	static void ribbon(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, float half, double behind,
							   float[] color, float alpha) {
		Vec3 middle = a.add(b).scale(0.5);
		Vec3 side = b.subtract(a).cross(middle);
		if (side.lengthSqr() < 1.0E-8) {
			return; // apunta justo a la cámara
		}
		side = side.normalize().scale(half);
		Vec3 back = middle.normalize().scale(behind);
		vertex(pose, buffer, a.add(side).add(back), color, alpha);
		vertex(pose, buffer, b.add(side).add(back), color, alpha);
		vertex(pose, buffer, b.subtract(side).add(back), color, alpha);
		vertex(pose, buffer, a.subtract(side).add(back), color, alpha);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float[] color, float alpha) {
		buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(color[0], color[1], color[2], alpha);
	}
}
