package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Energía que se acumula mientras el Pokémon se transforma, tick a tick:
 *
 * <ul>
 *   <li>dos columnas de burbujas que suben en hélice alrededor del jugador y se cierran sobre su cabeza;</li>
 *   <li>estrellas que la esfera atrae en espiral;</li>
 *   <li>un anillo de estrellitas doradas que gira en el suelo.</li>
 * </ul>
 */
final class ChargeEffect {

	private static final int HELIX_INTERVAL_TICKS = 2;
	private static final int HELIX_LIFE_TICKS = 34;
	private static final double HELIX_RADIUS = 1.15;
	private static final double HELIX_HEIGHT = 2.5;

	private static final int PULL_LIFE_TICKS = 14;
	private static final double PULL_RADIUS = 1.6;

	private static final double GROUND_RADIUS = 1.3;
	private static final double GROUND_SPEED = 0.33;

	private static final float[][][] BUBBLE_COLORS = {
			{MegaColors.MAGENTA, MegaColors.PINK},
			{MegaColors.WHITE, MegaColors.PINK},
			{MegaColors.PURPLE, MegaColors.MAGENTA}};

	private int age;

	void tick(Minecraft client, Vec3 feet, Vec3 orb, RandomSource random) {
		age++;
		if (age % HELIX_INTERVAL_TICKS == 0) {
			for (int side = 0; side < 2; side++) {
				helixBubble(client, feet, side * Math.PI + age * 0.12, random);
			}
		}
		pulledStar(client, orb, random);
		for (int side = 0; side < 2; side++) {
			double angle = -age * GROUND_SPEED + side * Math.PI;
			Vec3 at = feet.add(Math.cos(angle) * GROUND_RADIUS, 0.12, Math.sin(angle) * GROUND_RADIUS);
			MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR, at, new Vec3(0.0, 0.01, 0.0));
			if (star != null) {
				star.colors(MegaColors.WHITE, MegaColors.GOLD).shape(12, 0.09F, 0.1F, 0.3F);
			}
		}
	}

	private static void helixBubble(Minecraft client, Vec3 feet, double startAngle, RandomSource random) {
		MegaShapeParticle.Path path = life -> {
			double angle = startAngle + life * Math.PI * 1.6;
			double radius = HELIX_RADIUS * (1.0 - 0.75 * life * life);
			return feet.add(Math.cos(angle) * radius, 0.1 + HELIX_HEIGHT * life, Math.sin(angle) * radius);
		};
		MegaShapeParticle bubble = MegaShapeParticle.spawn(client, MegaParticles.MEGA_BUBBLE, path.at(0.0F), Vec3.ZERO);
		if (bubble != null) {
			bubble.follow(path).colors(BUBBLE_COLORS[random.nextInt(BUBBLE_COLORS.length)])
					.shape(HELIX_LIFE_TICKS, 0.07F + random.nextFloat() * 0.07F, 0.2F, 0.7F);
		}
	}

	private static void pulledStar(Minecraft client, Vec3 orb, RandomSource random) {
		double startAngle = random.nextDouble() * Math.PI * 2.0;
		double height = (random.nextDouble() - 0.4) * PULL_RADIUS;
		MegaShapeParticle.Path path = life -> {
			double left = 1.0 - life * life; // despacio al principio, cada vez más rápido
			double angle = startAngle + life * 1.8;
			return orb.add(Math.cos(angle) * PULL_RADIUS * left, height * left, Math.sin(angle) * PULL_RADIUS * left);
		};
		MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR, path.at(0.0F), Vec3.ZERO);
		if (star != null) {
			star.follow(path).colors(MegaColors.PURPLE, MegaColors.MAGENTA, MegaColors.WHITE)
					.shape(PULL_LIFE_TICKS, 0.12F + random.nextFloat() * 0.06F, 0.3F, 0.6F);
		}
	}
}
