package io.github.callmeiang.megaanim.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Cintas de energía del movimiento Z: salen del jugador hacia arriba, se abren, giran alrededor del camino y se juntan en
 * el Pokémon. Forma propia, calculada en cada fotograma.
 */
final class ZRibbons {

	private static final int COUNT = 7;
	private static final int PIECES = 22;
	/** Parte del camino que ocupa cada cinta. */
	private static final float LENGTH = 0.55F;
	/** De la primera cinta a la última, en parte del vuelo. */
	private static final float STAGGER = 0.3F;

	private final double[] angle = new double[COUNT];
	private final double[] spread = new double[COUNT];
	private final double[] lift = new double[COUNT];

	ZRibbons(RandomSource random) {
		for (int i = 0; i < COUNT; i++) {
			angle[i] = Math.PI * 2.0 * i / COUNT + random.nextDouble() * 0.5;
			spread[i] = 0.9 + random.nextDouble() * 0.8;
			lift[i] = 0.9 + random.nextDouble() * 1.3;
		}
	}

	/** Punto de la cinta {@code i} en la parte {@code along} (0 a 1) de su camino. */
	Vec3 at(int i, Vec3 from, Vec3 to, double along) {
		Vec3 way = to.subtract(from);
		Vec3 ahead = way.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
		Vec3 cross = ahead.cross(new Vec3(0.0, 1.0, 0.0));
		Vec3 side = cross.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : cross.normalize();
		Vec3 up = side.cross(ahead);
		double open = Math.sin(Math.PI * along);
		double turn = angle[i] + along * 4.5;
		return from.add(way.scale(along * along * 0.6 + along * 0.4))
				.add(0.0, lift[i] * open, 0.0)
				.add(side.scale(Math.cos(turn) * spread[i] * open)).add(up.scale(Math.sin(turn) * spread[i] * open));
	}

	/** Dónde va la cabeza de la cinta {@code i}, de 0 a 1. @param flight parte del vuelo, de 0 a 1 */
	static float head(int i, float flight) {
		return Mth.clamp((flight - STAGGER * i / (COUNT - 1)) / (1.0F - STAGGER), 0.0F, 1.0F);
	}

	static int count() {
		return COUNT;
	}

	/**
	 * @param flight parte del vuelo: en 1 ha llegado la última; pasado de ahí, las colas terminan de entrar
	 * @param colors un color por cinta, en orden
	 */
	void render(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, Vec3 from, Vec3 to, float flight, float[]... colors) {
		for (int i = 0; i < COUNT; i++) {
			float along = (flight - STAGGER * i / (COUNT - 1)) / (1.0F - STAGGER);
			float head = Mth.clamp(along, 0.0F, 1.0F);
			float tail = Mth.clamp(along - LENGTH, 0.0F, 1.0F);
			if (head <= tail) {
				continue;
			}
			float[] color = colors[i % colors.length];
			Vec3 previous = at(i, from, to, tail).subtract(camera);
			for (int piece = 1; piece <= PIECES; piece++) {
				float part = (float) piece / PIECES;
				Vec3 next = at(i, from, to, Mth.lerp(part, tail, head)).subtract(camera);
				// Fina en la cola y ancha cerca de la cabeza, que acaba en punta.
				float half = 0.13F * part * Math.min(1.0F, (1.0F - part) * 6.0F + 0.25F);
				EnergyBolts.ribbon(pose, buffer, previous, next, half * 0.4F, 0.0, MegaColors.WHITE, 1.0F);
				EnergyBolts.ribbon(pose, buffer, previous, next, half, 0.03, color, 0.85F);
				previous = next;
			}
		}
	}
}
