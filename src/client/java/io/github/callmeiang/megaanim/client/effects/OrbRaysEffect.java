package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Rayos de luz que salen de la esfera mientras el Pokémon se transforma: cada pocos ticks nace un rayo en una
 * dirección al azar, se estira desde la superficie de la esfera, brilla un momento y se recoge apagándose.
 *
 * <p>Cada rayo es una fila de {@value #DOTS_PER_RAY} puntos ({@link MegaDotParticle}): blancos junto a la esfera y del
 * color del rayo en la punta, cada vez más pequeños.</p>
 */
final class OrbRaysEffect {

	private static final int DOTS_PER_RAY = 8;
	/** Un rayo nuevo cada estos ticks. */
	private static final int SPAWN_INTERVAL_TICKS = 3;
	private static final int MAX_RAYS = 6;

	/** Dónde empieza el rayo, un poco por fuera de la esfera. */
	private static final double START_RADIUS = 0.24;
	private static final double MIN_LENGTH = 0.55;
	private static final double MAX_LENGTH = 1.0;

	private static final int GROW_TICKS = 3;
	private static final int SHINE_TICKS = 3;
	private static final int FADE_TICKS = 5;
	private static final int LIFE_TICKS = GROW_TICKS + SHINE_TICKS + FADE_TICKS;

	private final List<Ray> rays = new ArrayList<>();
	private final RandomSource random;
	private int age;

	OrbRaysEffect(RandomSource random) {
		this.random = random;
	}

	/** Anima los rayos un tick alrededor de {@code center} y, si toca, lanza uno nuevo. */
	void update(Minecraft client, Vec3 center) {
		age++;
		if (age % SPAWN_INTERVAL_TICKS == 0 && rays.size() < MAX_RAYS) {
			rays.add(new Ray(client, center, randomDirection(), MIN_LENGTH + random.nextDouble() * (MAX_LENGTH - MIN_LENGTH),
					MegaColors.random(random)));
		}
		Iterator<Ray> it = rays.iterator();
		while (it.hasNext()) {
			Ray ray = it.next();
			if (!ray.update(center)) {
				it.remove();
			}
		}
	}

	/** Apaga los rayos que haya, donde estén. */
	void stop() {
		for (Ray ray : rays) {
			ray.dismiss();
		}
		rays.clear();
	}

	private Vec3 randomDirection() {
		double yaw = random.nextDouble() * Math.PI * 2.0;
		double pitch = Math.asin(random.nextDouble() * 2.0 - 1.0);
		return new Vec3(Math.cos(pitch) * Math.cos(yaw), Math.sin(pitch), Math.cos(pitch) * Math.sin(yaw));
	}

	private static final class Ray {
		private final MegaDotParticle[] dots = new MegaDotParticle[DOTS_PER_RAY];
		private final Vec3 direction;
		private final double length;
		private final float[] color;
		private int age;

		private Ray(Minecraft client, Vec3 center, Vec3 direction, double length, float[] color) {
			this.direction = direction;
			this.length = length;
			this.color = color;
			for (int i = 0; i < DOTS_PER_RAY; i++) {
				dots[i] = OrbEffect.spawn(client, center);
			}
		}

		/** @return si sigue vivo */
		private boolean update(Vec3 center) {
			age++;
			if (age > LIFE_TICKS) {
				dismiss();
				return false;
			}
			// Se estira rápido, se queda y se recoge hacia la esfera mientras se apaga.
			float reach;
			float opacity;
			if (age <= GROW_TICKS) {
				reach = (float) age / GROW_TICKS;
				opacity = 1.0F;
			} else if (age <= GROW_TICKS + SHINE_TICKS) {
				reach = 1.0F;
				opacity = 1.0F;
			} else {
				float fade = (float) (age - GROW_TICKS - SHINE_TICKS) / FADE_TICKS;
				reach = 1.0F - 0.4F * fade;
				opacity = 1.0F - fade;
			}
			for (int i = 0; i < DOTS_PER_RAY; i++) {
				MegaDotParticle dot = dots[i];
				if (dot == null) {
					continue;
				}
				float along = (float) i / (DOTS_PER_RAY - 1);
				Vec3 position = center.add(direction.scale(START_RADIUS + length * along * reach));
				dot.place(position.x, position.y, position.z);
				// Blanco junto a la esfera, color del rayo en la punta.
				float white = 1.0F - along;
				dot.look(Mth.lerp(white, color[0], 1.0F), Mth.lerp(white, color[1], 1.0F), Mth.lerp(white, color[2], 1.0F),
						0.038F - 0.02F * along, opacity);
			}
			return true;
		}

		private void dismiss() {
			for (MegaDotParticle dot : dots) {
				if (dot != null) {
					dot.dismiss(3, 0.0, 0.0, 0.0);
				}
			}
		}
	}
}
