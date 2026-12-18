package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Dos espirales de puntos ({@link MegaDotParticle}) que suben enroscadas alrededor del jugador, una rosa y una
 * celeste: el vínculo entre entrenador y Pokémon.
 *
 * <p>Salen de los pies, abiertas, y se van cerrando mientras suben hasta {@code top}, donde se juntan y después se
 * forma el emblema. Cada espiral se dibuja como un trazo: su punta avanza y deja los puntos detrás, que giran
 * despacio, y suelta chispas ({@link MegaSparkParticle}) como estela. Al terminar, los puntos se apagan.</p>
 */
final class SpiralEffect {

	private static final int DOTS_PER_SPIRAL = 30;
	/** Vueltas completas de cada espiral de abajo arriba. */
	private static final double TURNS = 2.25;
	private static final double BOTTOM_RADIUS = 0.85;
	private static final double TOP_RADIUS = 0.1;
	/** Ticks que tarda la punta en llegar arriba. */
	static final int RISE_TICKS = 22;
	/** Ticks que se quedan dibujadas tras llegar arriba, antes de apagarse. */
	private static final int LINGER_TICKS = 1;
	private static final int FADE_TICKS = 6;
	/** Radianes por tick del giro lento de todo el trazo. */
	private static final double SPIN_SPEED = 0.05;
	/** Chispas que suelta la punta de cada espiral por tick mientras sube. */
	private static final int TRAIL_SPARKS_PER_TICK = 1;

	private static final float[][] COLORS = {MegaColors.MAGENTA, MegaColors.CYAN};

	private final MegaDotParticle[][] dots = new MegaDotParticle[2][DOTS_PER_SPIRAL];
	private final Vec3 bottom;
	private final Vec3 top;
	private int age;

	/**
	 * @param bottom centro de abajo (los pies del jugador)
	 * @param top    punto de arriba donde se juntan (justo debajo del símbolo)
	 */
	SpiralEffect(Vec3 bottom, Vec3 top) {
		this.bottom = bottom;
		this.top = top;
	}

	/** @return si sigue en marcha */
	boolean tick(Minecraft client) {
		age++;
		if (age > RISE_TICKS + LINGER_TICKS) {
			dismissAll();
			return false;
		}
		// La punta avanza rápido al principio y frena al llegar arriba.
		float progress = Mth.clamp((float) age / RISE_TICKS, 0.0F, 1.0F);
		float head = 1.0F - (1.0F - progress) * (1.0F - progress);
		for (int spiral = 0; spiral < 2; spiral++) {
			for (int i = 0; i < DOTS_PER_SPIRAL; i++) {
				float along = (float) i / (DOTS_PER_SPIRAL - 1);
				if (along > head) {
					break; // la punta aún no ha llegado aquí
				}
				Vec3 position = pointAt(spiral, along);
				MegaDotParticle dot = dots[spiral][i];
				if (dot == null) {
					dot = OrbEffect.spawn(client, MegaParticles.MEGA_ORB, position);
					dots[spiral][i] = dot;
					if (dot == null) {
						continue;
					}
				}
				dot.place(position.x, position.y, position.z);
				// Los puntos cerca de la punta, más grandes: se ve el trazo avanzar.
				float nearHead = Mth.clamp(1.0F - (head - along) * 6.0F, 0.0F, 1.0F);
				float[] color = COLORS[spiral];
				dot.look(color[0], color[1], color[2], 0.05F + 0.05F * nearHead, 1.0F);
			}
			// Mientras sube, la punta suelta chispas que se quedan atrás: deja estela.
			if (progress < 0.7F && client.level != null) {
				Vec3 tip = pointAt(spiral, head);
				for (int i = 0; i < TRAIL_SPARKS_PER_TICK; i++) {
					client.level.addParticle(MegaParticles.MEGA_SPARK, tip.x, tip.y, tip.z,
							(client.level.random.nextDouble() - 0.5) * 0.04, -0.01,
							(client.level.random.nextDouble() - 0.5) * 0.04);
				}
			}
		}
		return true;
	}

	/** Punto de la espiral {@code spiral} (0 o 1) a la altura relativa {@code along} (0 abajo, 1 arriba). */
	private Vec3 pointAt(int spiral, float along) {
		double angle = spiral * Math.PI + along * TURNS * Math.PI * 2.0 + age * SPIN_SPEED;
		double radius = Mth.lerp(along, BOTTOM_RADIUS, TOP_RADIUS);
		double y = Mth.lerp(along, bottom.y + 0.1, top.y);
		double x = Mth.lerp(along, bottom.x, top.x) + Math.cos(angle) * radius;
		double z = Mth.lerp(along, bottom.z, top.z) + Math.sin(angle) * radius;
		return new Vec3(x, y, z);
	}

	/** Se apagan donde están, con una pequeña subida. */
	void dismissAll() {
		for (MegaDotParticle[] spiral : dots) {
			for (MegaDotParticle dot : spiral) {
				if (dot != null) {
					dot.dismiss(FADE_TICKS, 0.0, 0.015, 0.0);
				}
			}
		}
	}
}
