package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Onda expansiva al estallar la esfera: dos anillos de puntos ({@link MegaDotParticle}) que se abren desde el
 * activador, uno horizontal y otro vertical (de cara al frente del jugador), y se apagan mientras crecen.
 */
final class ShockwaveEffect {

	private static final int DOTS_PER_RING = 40;
	private static final double START_RADIUS = 0.2;
	private static final double END_RADIUS = 2.2;
	private static final int TICKS = 12;

	private final MegaDotParticle[][] rings = new MegaDotParticle[2][DOTS_PER_RING];
	private final Vec3 center;
	/** Giro del anillo vertical, en radianes: queda de cara al frente del cuerpo (se ve redondo desde delante). */
	private final float verticalYaw;
	private int age;

	/**
	 * @param center  centro de la onda (la esfera)
	 * @param bodyYaw hacia dónde mira el cuerpo del jugador, en grados
	 */
	ShockwaveEffect(Minecraft client, Vec3 center, float bodyYaw) {
		this.center = center;
		this.verticalYaw = -bodyYaw * Mth.DEG_TO_RAD;
		for (MegaDotParticle[] ring : rings) {
			for (int i = 0; i < DOTS_PER_RING; i++) {
				ring[i] = OrbEffect.spawn(client, center);
			}
		}
	}

	/** @return si sigue en marcha */
	boolean tick() {
		age++;
		if (age > TICKS) {
			for (MegaDotParticle[] ring : rings) {
				for (MegaDotParticle dot : ring) {
					if (dot != null) {
						dot.dismiss(2, 0.0, 0.0, 0.0);
					}
				}
			}
			return false;
		}
		float progress = (float) age / TICKS;
		float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
		double radius = Mth.lerp(eased, START_RADIUS, END_RADIUS);
		float opacity = 1.0F - progress;
		for (int ring = 0; ring < 2; ring++) {
			float[] color = ring == 0 ? MegaColors.PINK : MegaColors.CYAN;
			for (int i = 0; i < DOTS_PER_RING; i++) {
				MegaDotParticle dot = rings[ring][i];
				if (dot == null) {
					continue;
				}
				double angle = Math.PI * 2.0 * i / DOTS_PER_RING;
				Vec3 offset = ring == 0
						? new Vec3(Math.cos(angle), 0.0, Math.sin(angle))
						: new Vec3(Math.cos(angle), Math.sin(angle), 0.0).yRot(verticalYaw);
				Vec3 position = center.add(offset.scale(radius));
				dot.place(position.x, position.y, position.z);
				// Los primeros ticks, casi blanca.
				float white = Math.max(0.0F, 1.0F - progress * 3.0F);
				dot.look(Mth.lerp(white, color[0], 1.0F), Mth.lerp(white, color[1], 1.0F), Mth.lerp(white, color[2], 1.0F),
						0.05F - 0.02F * progress, opacity);
			}
		}
		return true;
	}
}
