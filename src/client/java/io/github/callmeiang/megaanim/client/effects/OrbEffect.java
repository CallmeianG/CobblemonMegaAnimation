package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.world.phys.Vec3;

/**
 * Esfera de luz en el activador, hecha de puntos ({@link MegaDotParticle}).
 *
 * <ul>
 *   <li><b>Capa exterior:</b> {@value #OUTER_DOTS} puntos repartidos por la superficie (espiral de Fibonacci) que giran
 *       despacio, cada uno con un color de la paleta que va cambiando.</li>
 *   <li><b>Capa interior:</b> {@value #INNER_DOTS} puntos más claros que giran al revés: la esfera se ve llena.</li>
 *   <li><b>Núcleo:</b> un punto blanco grande que late.</li>
 *   <li><b>Anillos:</b> dos anillos inclinados de {@value #RING_DOTS} puntos que giran rápido en sentidos opuestos,
 *       como energía orbitando la piedra.</li>
 * </ul>
 * La esfera crece al formarse y late. Al estallar ({@link #pop}), el núcleo da un destello y los puntos salen hacia
 * fuera y se apagan.
 */
final class OrbEffect {

	private static final int OUTER_DOTS = 64;
	private static final int INNER_DOTS = 24;
	private static final int RING_DOTS = 18;
	private static final int RINGS = 2;

	private static final double FULL_RADIUS = 0.2;
	private static final double INNER_RADIUS = 0.11;
	private static final double RING_RADIUS = 0.34;
	/** Inclinación de cada anillo respecto al suelo, en radianes. */
	private static final double[] RING_TILTS = {0.55, -0.55};
	private static final int GROW_TICKS = 16;
	/** Radianes por tick del giro de la capa exterior; la interior gira al revés y algo más rápido. */
	private static final double SPIN_SPEED = 0.08;
	private static final double RING_SPEED = 0.22;

	private static final float DOT_SIZE = 0.04F;
	private static final float INNER_SIZE = 0.035F;
	private static final float RING_SIZE = 0.03F;
	private static final float CORE_SIZE = 0.12F;
	private static final float FLASH_SIZE = 0.45F;

	/** Puntos de la superficie de una esfera de radio 1, repartidos de forma uniforme. */
	private static final Vec3[] OUTER_DIRECTIONS = fibonacciSphere(OUTER_DOTS);
	private static final Vec3[] INNER_DIRECTIONS = fibonacciSphere(INNER_DOTS);

	private final MegaDotParticle[] outer = new MegaDotParticle[OUTER_DOTS];
	private final MegaDotParticle[] inner = new MegaDotParticle[INNER_DOTS];
	private final MegaDotParticle[][] rings = new MegaDotParticle[RINGS][RING_DOTS];
	private final MegaDotParticle core;
	private int age;

	OrbEffect(Minecraft client, Vec3 center) {
		for (int i = 0; i < OUTER_DOTS; i++) {
			outer[i] = spawn(client, center);
		}
		for (int i = 0; i < INNER_DOTS; i++) {
			inner[i] = spawn(client, center);
		}
		for (int ring = 0; ring < RINGS; ring++) {
			for (int i = 0; i < RING_DOTS; i++) {
				rings[ring][i] = spawn(client, center);
			}
		}
		core = spawn(client, center);
	}

	/** Lleva la esfera a su sitio y la anima un tick. */
	void update(Vec3 center) {
		age++;
		float grown = Math.min(1.0F, (float) age / GROW_TICKS);
		float eased = 1.0F - (1.0F - grown) * (1.0F - grown);
		double pulse = 1.0 + 0.08 * Math.sin(age * 0.5);

		double radius = FULL_RADIUS * eased * pulse;
		for (int i = 0; i < OUTER_DOTS; i++) {
			if (outer[i] != null) {
				Vec3 position = center.add(outerDirection(i).scale(radius));
				outer[i].place(position.x, position.y, position.z);
				float[] color = MegaColors.cycle(age / 10.0F + i * 0.37F);
				outer[i].look(color[0], color[1], color[2], DOT_SIZE, 1.0F);
			}
		}

		double innerRadius = INNER_RADIUS * eased * pulse;
		for (int i = 0; i < INNER_DOTS; i++) {
			if (inner[i] != null) {
				Vec3 position = center.add(innerDirection(i).scale(innerRadius));
				inner[i].place(position.x, position.y, position.z);
				// Mezcla con blanco: el interior brilla más que la superficie.
				float[] color = MegaColors.cycle(age / 8.0F + i * 0.53F + 2.0F);
				inner[i].look(lighten(color[0]), lighten(color[1]), lighten(color[2]), INNER_SIZE, 0.85F);
			}
		}

		// Los anillos aparecen cuando la esfera ya está casi formada.
		float ringOpacity = Math.max(0.0F, (grown - 0.5F) * 2.0F);
		double ringRadius = RING_RADIUS * eased;
		for (int ring = 0; ring < RINGS; ring++) {
			for (int i = 0; i < RING_DOTS; i++) {
				MegaDotParticle dot = rings[ring][i];
				if (dot != null) {
					Vec3 position = center.add(ringPoint(ring, i).scale(ringRadius));
					dot.place(position.x, position.y, position.z);
					float[] color = ring == 0 ? MegaColors.PINK : MegaColors.CYAN;
					dot.look(color[0], color[1], color[2], RING_SIZE, 0.9F * ringOpacity);
				}
			}
		}

		if (core != null) {
			core.place(center.x, center.y, center.z);
			float corePulse = 1.0F + 0.2F * (float) Math.sin(age * 0.7);
			core.look(1.0F, 0.95F, 1.0F, CORE_SIZE * eased * corePulse, 0.95F);
		}
	}

	/** Estalla: destello del núcleo y cada punto sale hacia fuera desde el centro y se apaga. */
	void pop() {
		for (int i = 0; i < OUTER_DOTS; i++) {
			if (outer[i] != null) {
				Vec3 velocity = outerDirection(i).scale(0.18);
				outer[i].dismiss(9, velocity.x, velocity.y, velocity.z);
			}
		}
		for (int i = 0; i < INNER_DOTS; i++) {
			if (inner[i] != null) {
				Vec3 velocity = innerDirection(i).scale(0.10);
				inner[i].dismiss(7, velocity.x, velocity.y, velocity.z);
			}
		}
		for (int ring = 0; ring < RINGS; ring++) {
			for (int i = 0; i < RING_DOTS; i++) {
				if (rings[ring][i] != null) {
					Vec3 velocity = ringPoint(ring, i).scale(0.22);
					rings[ring][i].dismiss(10, velocity.x, velocity.y, velocity.z);
				}
			}
		}
		if (core != null) {
			core.look(1.0F, 1.0F, 1.0F, FLASH_SIZE, 1.0F);
			core.dismiss(6, 0.0, 0.0, 0.0);
		}
	}

	/** Se corta sin final: los puntos se apagan donde están. */
	void drop() {
		for (MegaDotParticle dot : outer) {
			dropDot(dot);
		}
		for (MegaDotParticle dot : inner) {
			dropDot(dot);
		}
		for (MegaDotParticle[] ring : rings) {
			for (MegaDotParticle dot : ring) {
				dropDot(dot);
			}
		}
		dropDot(core);
	}

	private static void dropDot(MegaDotParticle dot) {
		if (dot != null) {
			dot.dismiss(4, 0.0, 0.0, 0.0);
		}
	}

	private Vec3 outerDirection(int i) {
		return OUTER_DIRECTIONS[i].yRot((float) (age * SPIN_SPEED));
	}

	private Vec3 innerDirection(int i) {
		return INNER_DIRECTIONS[i].yRot((float) (-age * SPIN_SPEED * 1.6));
	}

	/** Punto {@code i} del anillo {@code ring} (radio 1): un círculo que gira, inclinado y girado sobre sí mismo. */
	private Vec3 ringPoint(int ring, int i) {
		double direction = ring == 0 ? 1.0 : -1.0;
		double angle = Math.PI * 2.0 * i / RING_DOTS + direction * age * RING_SPEED;
		Vec3 flat = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
		return flat.xRot((float) RING_TILTS[ring]).yRot((float) (age * 0.03 + ring * Math.PI / 2.0));
	}

	private static float lighten(float channel) {
		return channel + (1.0F - channel) * 0.5F;
	}

	private static Vec3[] fibonacciSphere(int count) {
		Vec3[] directions = new Vec3[count];
		double golden = Math.PI * (3.0 - Math.sqrt(5.0));
		for (int i = 0; i < count; i++) {
			double y = 1.0 - 2.0 * (i + 0.5) / count;
			double ring = Math.sqrt(1.0 - y * y);
			double angle = golden * i;
			directions[i] = new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
		}
		return directions;
	}

	static MegaDotParticle spawn(Minecraft client, Vec3 at) {
		Particle particle = client.particleEngine.createParticle(MegaParticles.MEGA_DOT, at.x, at.y, at.z, 0.0, 0.0, 0.0);
		return particle instanceof MegaDotParticle dot ? dot : null;
	}
}
