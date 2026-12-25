package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.Vec3;

/**
 * Esfera de luz en el activador, hecha de burbujas ({@link MegaDotParticle} con la textura de {@code mega_orb}):
 *
 * <ul>
 *   <li><b>Núcleo:</b> una burbuja grande que late y cambia de color.</li>
 *   <li><b>Anillos:</b> dos anillos inclinados de {@value #RING_BUBBLES} burbujas que giran en sentidos opuestos, como
 *       energía orbitando la piedra.</li>
 * </ul>
 * Crece al formarse. Al estallar ({@link #pop}) las burbujas salen hacia fuera; el destello lo pone
 * {@link BurstEffect}.
 */
final class OrbEffect {

	private static final int RING_BUBBLES = 7;
	private static final int RINGS = 2;
	private static final double RING_RADIUS = 0.36;
	/** Inclinación de cada anillo respecto al suelo, en radianes. */
	private static final double[] RING_TILTS = {0.6, -0.6};
	private static final double RING_SPEED = 0.26;
	private static final int GROW_TICKS = 12;
	/** Cuánto se acerca a la cámara, en bloques: algo más que medio brazo en diagonal. */
	private static final double CAMERA_PULL = 0.3;

	private static final float[][] CORE_COLORS = {MegaColors.MAGENTA, MegaColors.PINK, MegaColors.WHITE};
	private static final float CORE_SIZE = 0.17F;
	private static final float RING_SIZE = 0.055F;

	private final MegaDotParticle core;
	private final MegaDotParticle[][] rings = new MegaDotParticle[RINGS][RING_BUBBLES];
	private int age;

	OrbEffect(Minecraft client, Vec3 center) {
		core = spawn(client, MegaParticles.MEGA_ORB, center);
		for (MegaDotParticle[] ring : rings) {
			for (int i = 0; i < RING_BUBBLES; i++) {
				ring[i] = spawn(client, MegaParticles.MEGA_ORB, center);
			}
		}
	}

	/** Lleva la esfera a su sitio y la anima un tick. */
	void update(Minecraft client, Vec3 activator) {
		Vec3 center = towardsCamera(client, activator);
		age++;
		float grown = Math.min(1.0F, (float) age / GROW_TICKS);
		float eased = 1.0F - (1.0F - grown) * (1.0F - grown);
		if (core != null) {
			core.place(center.x, center.y, center.z);
			float pulse = 1.0F + 0.14F * (float) Math.sin(age * 0.6);
			float[] color = MegaColors.gradient(CORE_COLORS, 0.5F + 0.5F * (float) Math.sin(age * 0.2));
			core.look(color[0], color[1], color[2], CORE_SIZE * eased * pulse, 1.0F);
		}
		for (int ring = 0; ring < RINGS; ring++) {
			float[] color = ring == 0 ? MegaColors.MAGENTA : MegaColors.CYAN;
			for (int i = 0; i < RING_BUBBLES; i++) {
				MegaDotParticle bubble = rings[ring][i];
				if (bubble != null) {
					Vec3 position = center.add(ringPoint(ring, i).scale(RING_RADIUS * eased));
					bubble.place(position.x, position.y, position.z);
					// De mayor a menor: cada anillo parece una estela que gira.
					float tail = 1.0F - 0.6F * i / RING_BUBBLES;
					bubble.look(color[0], color[1], color[2], RING_SIZE * tail * eased, 1.0F);
				}
			}
		}
	}

	/**
	 * Acerca un poco la esfera a la cámara, en línea recta: se ve en el mismo punto de la pantalla, pero el brazo o la
	 * cabeza ya no la cortan por la mitad.
	 */
	static Vec3 towardsCamera(Minecraft client, Vec3 activator) {
		return towardsCamera(client, activator, CAMERA_PULL);
	}

	/** @param pull cuánto se acerca, en bloques */
	static Vec3 towardsCamera(Minecraft client, Vec3 activator, double pull) {
		Vec3 toCamera = client.gameRenderer.getMainCamera().getPosition().subtract(activator);
		double distance = toCamera.length();
		return distance < 2.0 * pull ? activator : activator.add(toCamera.scale(pull / distance));
	}

	/** Estalla: el núcleo desaparece en el destello y los anillos salen hacia fuera. */
	void pop() {
		if (core != null) {
			core.dismiss(2, 0.0, 0.0, 0.0);
		}
		for (int ring = 0; ring < RINGS; ring++) {
			for (int i = 0; i < RING_BUBBLES; i++) {
				if (rings[ring][i] != null) {
					Vec3 velocity = ringPoint(ring, i).scale(0.25);
					rings[ring][i].dismiss(10, velocity.x, velocity.y, velocity.z);
				}
			}
		}
	}

	/** Se corta sin final: se apaga donde está. */
	void drop() {
		if (core != null) {
			core.dismiss(4, 0.0, 0.0, 0.0);
		}
		for (MegaDotParticle[] ring : rings) {
			for (MegaDotParticle bubble : ring) {
				if (bubble != null) {
					bubble.dismiss(4, 0.0, 0.0, 0.0);
				}
			}
		}
	}

	/** Burbuja {@code i} del anillo {@code ring} (radio 1), en un círculo inclinado que gira. */
	private Vec3 ringPoint(int ring, int i) {
		double direction = ring == 0 ? 1.0 : -1.0;
		// Juntas en medio círculo, una detrás de otra.
		double angle = direction * (age * RING_SPEED - i * 0.45);
		Vec3 flat = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
		return flat.xRot((float) RING_TILTS[ring]).yRot((float) (age * 0.03 + ring * Math.PI / 2.0));
	}

	/** Un punto de luz controlado, con la textura pequeña de {@code mega_dot}. */
	static MegaDotParticle spawn(Minecraft client, Vec3 at) {
		return spawn(client, MegaParticles.MEGA_DOT, at);
	}

	static MegaDotParticle spawn(Minecraft client, SimpleParticleType type, Vec3 at) {
		return client.particleEngine.createParticle(type, at.x, at.y, at.z, 0.0, 0.0, 0.0)
				instanceof MegaDotParticle dot ? dot : null;
	}
}
