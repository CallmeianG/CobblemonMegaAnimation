package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Guion de los efectos de cada derrota. Los ticks son los de su animación. */
final class DefeatEffects {

	private static final float[] WHITE = MegaColors.WHITE;
	private static final float[] WATER = {0.35F, 0.72F, 1.0F};
	private static final float[] GLOOM = {0.24F, 0.26F, 0.5F};
	private static final float[] NIGHT = {0.12F, 0.12F, 0.28F};
	private static final float[] STORM = {0.42F, 0.45F, 0.55F};
	private static final float[] ASH = {0.78F, 0.78F, 0.8F};
	private static final float[] GRAY = {0.5F, 0.5F, 0.54F};
	private static final float[] RED = {0.95F, 0.16F, 0.14F};
	private static final float[] ORANGE = {1.0F, 0.52F, 0.15F};
	private static final float[] CRIMSON = {0.5F, 0.02F, 0.12F};
	private static final float[] PURPLE = {0.42F, 0.08F, 0.62F};
	private static final float[] GOLD = {1.0F, 0.82F, 0.35F};
	private static final float[] SOUL = {0.72F, 0.92F, 1.0F};

	private DefeatEffects() {
	}

	static void tick(BattleEndEffects.Scene s) {
		switch (s.name) {
			case "defeat_knees" -> knees(s);
			case "defeat_faint" -> faint(s);
			case "defeat_cry" -> cry(s);
			case "defeat_facepalm" -> facepalm(s);
			case "defeat_tantrum" -> tantrum(s);
			case "defeat_corner" -> corner(s);
			case "defeat_respect" -> respect(s);
			case "defeat_revenge" -> revenge(s);
			case "defeat_ash" -> ash(s);
			case "defeat_shrug" -> shrug(s);
			case "defeat_scream" -> scream(s);
			case "defeat_blastoff" -> blastOff(s);
			default -> rainCloud(s, 10, Integer.MAX_VALUE);
		}
	}

	/** Nubecita que llueve solo sobre él. */
	private static void rainCloud(BattleEndEffects.Scene s, int from, int to) {
		if (!s.between(from, to)) {
			return;
		}
		if (s.age % 2 == 0) {
			s.cloud(0.9, 0.55, STORM, GRAY, GLOOM);
		}
		Vec3 drop = s.headTop().add(s.spread(0.6), 0.75, s.spread(0.4));
		s.drop(drop, Vec3.ZERO, 16, 0.05F, WATER);
	}

	/** Rayas de desánimo que bajan sobre él. */
	private static void gloomLines(BattleEndEffects.Scene s) {
		if (s.age % 5 == 0) {
			Vec3 top = s.headTop().add(s.spread(0.55), 0.45, s.spread(0.35));
			int length = 7 + s.random.nextInt(5);
			for (int i = 0; i < length; i++) {
				Vec3 at = top.add(0.0, -0.065 * i, 0.0);
				s.shape(MegaParticles.MEGA_FLASH, 16, 0.045F, life -> at.add(0.0, -0.15 * life, 0.0), i % 2 == 0 ? NIGHT : GLOOM);
			}
		}
	}

	private static void knees(BattleEndEffects.Scene s) {
		if (s.at(21)) {
			DynamaxParticles.dust(s.client, s.level, s.feet(), 0.6, 14, s.random);
		}
		if (s.at(55) || s.at(67) || s.at(79)) {
			// El puñetazo en el suelo.
			Vec3 hand = s.rightHand();
			Vec3 ground = new Vec3(hand.x, s.feet().y, hand.z);
			DynamaxParticles.dust(s.client, s.level, ground, 0.25, 12, s.random);
			s.burst(ground.add(0.0, 0.1, 0.0), 7, 0.5, 0.06F, GRAY, WHITE);
		}
		rainCloud(s, 26, 108);
	}

	/** El alma se le escapa... y vuelve justo antes de que se levante. */
	private static void faint(BattleEndEffects.Scene s) {
		if (s.between(8, 26) && s.age % 3 == 0) {
			double angle = s.age * 0.9;
			Vec3 at = s.headTop().add(Math.cos(angle) * 0.45, 0.1, Math.sin(angle) * 0.45);
			s.pop(MegaParticles.MEGA_STAR, at, 10, 0.13F, WHITE, GOLD);
		}
		if (s.at(33)) {
			DynamaxParticles.dust(s.client, s.level, s.feet(), 1.0, 26, s.random);
			s.groundWave(1.8, 0, ASH);
		}
		if (s.between(50, 100)) {
			double up = s.age < 84 ? Mth.smoothstep(Math.min(1.0, (s.age - 50) / 26.0)) : 1.0 - Mth.smoothstep(Math.min(1.0, (s.age - 84) / 14.0));
			double sway = Math.sin(s.age * 0.25) * 0.18;
			Vec3 body = s.chest();
			Vec3 soul = body.add(sway, 0.25 + up * 1.5, 0.0);
			s.shape(MegaParticles.MEGA_BUBBLE, 4, 0.26F, life -> soul, WHITE, SOUL);
			for (int i = 0; i < 3; i++) {
				double part = i / 3.0;
				Vec3 tail = body.lerp(soul, part).add(Math.sin(s.age * 0.3 + part * 4.0) * 0.08, 0.0, 0.0);
				s.shape(MegaParticles.MEGA_BUBBLE, 4, 0.05F + 0.12F * (float) part, life -> tail, SOUL);
			}
			if (s.age % 6 == 0) {
				s.vanilla(ParticleTypes.SOUL, soul, 0.0, 0.03, 0.0);
			}
		}
	}

	private static void cry(BattleEndEffects.Scene s) {
		if (s.between(12, 43) && s.age % 2 == 0) {
			Vec3 eye = s.joint(s.age % 4 == 0 ? ActivatorAnchor.RIGHT_EYE : ActivatorAnchor.LEFT_EYE);
			s.drop(eye, new Vec3(s.spread(0.4), 0.2, s.spread(0.4)), 13, 0.06F, WATER);
		}
		if (s.between(44, 90)) {
			// Dos fuentes, una por ojo.
			for (int side = -1; side <= 1; side += 2) {
				Vec3 eye = s.joint(side > 0 ? ActivatorAnchor.RIGHT_EYE : ActivatorAnchor.LEFT_EYE);
				Vec3 out = s.near(side * (1.1 + s.random.nextDouble() * 0.5), 0.0, 0.5).subtract(s.feet());
				s.drop(eye, new Vec3(out.x, 2.6 + s.random.nextDouble() * 0.7, out.z), 26, 0.09F, WATER);
				s.drop(eye, new Vec3(out.x * 0.7, 2.0 + s.random.nextDouble() * 0.6, out.z * 0.7), 24, 0.07F, WATER);
			}
			if (s.age % 2 == 0) {
				s.vanilla(ParticleTypes.SPLASH, s.near((s.random.nextBoolean() ? 1.0 : -1.0) * (1.1 + s.spread(0.4)), 0.05, 0.6 + s.spread(0.4)), 0.0, 0.1, 0.0);
			}
		}
	}

	private static void facepalm(BattleEndEffects.Scene s) {
		if (s.at(20)) {
			s.burst(s.rightHand(), 8, 0.6, 0.07F, WHITE, GOLD);
		}
		if (s.at(30) || s.at(48)) {
			// La gota de vergüenza, grande y despacio por la sien.
			Vec3 temple = s.near(0.36, 1.98, 0.2);
			s.shape(MegaParticles.TEAR, 26, 0.15F, life -> temple.add(0.0, -0.38 * life, 0.0), WHITE, WATER, WATER);
		}
		if (s.at(72)) {
			for (int i = 0; i < 4; i++) {
				Vec3 mouth = s.near(s.spread(0.08), 1.5, 0.35);
				Vec3 far = s.near(s.spread(0.3), 1.25, 1.1);
				s.shape(MegaParticles.MEGA_BUBBLE, 20 + i * 2, 0.09F, life -> mouth.lerp(far, DynamaxParticles.slowing(life)), WHITE, ASH);
			}
		}
		if (s.age > 24) {
			gloomLines(s);
		}
	}

	private static void tantrum(BattleEndEffects.Scene s) {
		if (s.every(6, 9, 43) || s.at(53)) {
			boolean big = s.at(53);
			DynamaxParticles.dust(s.client, s.level, s.feet(), big ? 1.4 : 0.4, big ? 34 : 8, s.random);
			if (big) {
				s.groundWave(3.0, 0, RED, ORANGE);
			}
		}
		if (s.every(4, 4, 98)) {
			// Humo por las orejas.
			for (int side = -1; side <= 1; side += 2) {
				Vec3 ear = s.headTop().add(0.0, -0.35, 0.0);
				Vec3 out = s.near(side * 0.9, 0.55, 0.0).subtract(s.feet());
				s.shape(MegaParticles.MEGA_BUBBLE, 14, 0.12F, life -> ear.add(out.scale(0.35 + 0.65 * DynamaxParticles.slowing(life))), WHITE, ASH, GRAY);
			}
		}
		if (s.every(12, 10, 62) || s.at(72)) {
			s.vanilla(ParticleTypes.ANGRY_VILLAGER, s.headTop().add(s.spread(0.4), 0.0, s.spread(0.4)), 0.0, 0.0, 0.0);
			s.burst(s.headTop(), 5, 0.6, 0.08F, RED, ORANGE);
		}
	}

	private static void corner(BattleEndEffects.Scene s) {
		if (s.between(24, 116)) {
			gloomLines(s);
			if (s.age % 2 == 0) {
				double angle = s.random.nextDouble() * Math.PI * 2.0;
				Vec3 ground = s.feet().add(Math.cos(angle) * 0.9, 0.08, Math.sin(angle) * 0.9);
				s.shape(MegaParticles.MEGA_FLASH, 24, 0.14F, life -> ground.add(0.0, life * 0.5, 0.0), NIGHT, GLOOM, NIGHT);
			}
		}
		if (s.every(4, 64, 98)) {
			// El dedo que dibuja círculos en el suelo.
			Vec3 finger = s.rightHand();
			s.shape(MegaParticles.CONFETTI, 20, 0.05F, life -> new Vec3(finger.x, s.feet().y + 0.05, finger.z), ASH);
		}
	}

	/** Buen perdedor: luz cálida y sin dramas. */
	private static void respect(BattleEndEffects.Scene s) {
		if (s.every(4, 26, 94)) {
			double angle = s.random.nextDouble() * Math.PI * 2.0;
			Vec3 low = s.feet().add(Math.cos(angle) * 1.0, 0.1, Math.sin(angle) * 1.0);
			s.shape(MegaParticles.MEGA_FLASH, 30, 0.06F, life -> low.add(0.0, life * 2.0, 0.0), WHITE, GOLD);
		}
		if (s.at(67)) {
			s.pop(MegaParticles.MEGA_STAR, s.rightHand().add(0.0, 0.25, 0.0), 18, 0.32F, WHITE, GOLD);
			s.burst(s.rightHand(), 12, 0.8, 0.08F, GOLD, WHITE);
		}
	}

	private static void revenge(BattleEndEffects.Scene s) {
		if (s.between(8, 114)) {
			int strength = s.age < 41 ? 2 + s.age / 12 : 8;
			s.aura(strength, s.age < 41 ? 1.3 : 2.5, 0.17F, RED, CRIMSON, PURPLE, NIGHT);
		}
		if (s.at(41)) {
			s.groundWave(3.2, 30, CRIMSON, PURPLE);
			s.ring(s.rightHand(), 1.4, 0.1F, RED);
			s.burst(s.rightHand(), 14, 1.0, 0.1F, RED, CRIMSON);
		}
		if (s.at(63)) {
			s.burst(s.rightHand(), 18, 1.0, 0.1F, RED, PURPLE);
		}
		if (s.at(96)) {
			s.pop(MegaParticles.MEGA_STAR, s.joint(ActivatorAnchor.LEFT_EYE), 16, 0.24F, WHITE, RED);
		}
	}

	/** Consumido hasta quedar en blanco: la ceniza se le va con el viento. */
	private static void ash(BattleEndEffects.Scene s) {
		if (s.at(16)) {
			s.burst(s.chest(), 20, 1.4, 0.1F, WHITE, ASH);
			s.ring(s.chest(), 1.6, 0.08F, WHITE);
		}
		if (s.between(20, 108)) {
			Vec3 wind = s.near(1.6, 0.0, -0.5).subtract(s.feet());
			for (int i = 0; i < 2; i++) {
				Vec3 from = s.chest().add(s.spread(0.4), s.spread(0.55), s.spread(0.3));
				double wave = s.random.nextDouble() * 6.0;
				s.shape(i == 0 ? MegaParticles.CONFETTI : MegaParticles.MEGA_FLASH, 34 + s.random.nextInt(14), 0.045F, life ->
						from.add(wind.scale(life * life)).add(0.0, life * 0.9 + Math.sin(wave + life * 8.0) * 0.08, 0.0), WHITE, ASH, GRAY);
			}
			if (s.age % 3 == 0) {
				s.vanilla(ParticleTypes.WHITE_ASH, s.chest().add(s.spread(0.8), 0.6, s.spread(0.8)), 0.0, 0.0, 0.0);
			}
		}
	}

	private static void shrug(BattleEndEffects.Scene s) {
		if (s.at(13) || s.at(35)) {
			for (Vec3 hand : new Vec3[] {s.rightHand(), s.leftHand()}) {
				s.pop(MegaParticles.MEGA_STAR, hand.add(0.0, 0.25, 0.0), 14, 0.15F, WHITE, SOUL);
			}
		}
		if (s.at(55) || s.at(64)) {
			Vec3 temple = s.near(-0.36, 1.98, 0.15);
			s.shape(MegaParticles.TEAR, 20, 0.12F, life -> temple.add(0.0, -0.32 * life, 0.0), WHITE, WATER, WATER);
		}
		if (s.at(81)) {
			// Se lo quita de encima.
			Vec3 hand = s.rightHand();
			Vec3 far = s.near(2.2, 1.4, 0.8);
			for (int i = 0; i < 7; i++) {
				Vec3 loose = far.add(s.spread(0.5), s.spread(0.4), s.spread(0.5));
				s.shape(MegaParticles.MEGA_BUBBLE, 14 + i, 0.09F, life -> hand.lerp(loose, DynamaxParticles.slowing(life)), WHITE, ASH);
			}
		}
	}

	/** Tormenta de película: lluvia y relámpagos a su espalda. */
	private static void scream(BattleEndEffects.Scene s) {
		if (s.between(24, 108)) {
			for (int i = 0; i < 4; i++) {
				Vec3 top = s.near(s.spread(2.6), 4.6, s.spread(2.6));
				s.drop(top, new Vec3(0.0, -3.0, 0.0), 14, 0.055F, WATER);
			}
			if (s.age % 2 == 0) {
				s.vanilla(ParticleTypes.SPLASH, s.near(s.spread(2.4), 0.05, s.spread(2.4)), 0.0, 0.05, 0.0);
			}
		}
		if (s.at(46) || s.at(60) || s.at(76)) {
			Vec3 low = s.near(s.at(60) ? -2.6 : 2.6 - (s.at(46) ? 2.4 : 0.0), 0.0, -3.4);
			Vec3 high = low.add(s.spread(1.5), 9.0, s.spread(1.0));
			s.bolts.bolt(() -> high, () -> low, 0.16F, 7, SOUL, s.random);
			s.bolts.bolt(() -> high, () -> low.add(0.8, 0.0, 0.4), 0.08F, 6, WATER, s.random);
			s.burst(low, 18, 1.5, 0.13F, SOUL, WHITE);
		}
		if (s.at(46)) {
			s.groundWave(3.0, 20, WATER, WHITE);
			s.ring(s.headTop(), 2.0, 0.09F, WHITE, SOUL);
		}
	}

	/** Sale volando, da vueltas, brilla arriba como una estrella y se estampa. */
	private static void blastOff(BattleEndEffects.Scene s) {
		if (s.at(12)) {
			Vec3 feet = s.feet().add(0.0, 0.3, 0.0);
			s.burst(feet, 40, 2.2, 0.24F, ORANGE, RED, GOLD);
			s.groundWave(3.2, 40, ORANGE, GOLD);
			s.vanilla(ParticleTypes.EXPLOSION, feet, 0.0, 0.0, 0.0);
		}
		if (s.between(13, 34)) {
			Vec3 body = s.chest();
			for (int i = 0; i < 2; i++) {
				Vec3 at = body.add(s.spread(0.2), s.spread(0.2), s.spread(0.2));
				s.shape(MegaParticles.MEGA_BUBBLE, 20, 0.17F, life -> at, WHITE, ASH, GRAY);
			}
		}
		if (s.at(34)) {
			Vec3 at = s.chest();
			s.pop(MegaParticles.MEGA_STAR, at, 16, 0.8F, WHITE, GOLD);
			s.burst(at, 16, 1.2, 0.1F, GOLD, WHITE);
		}
		if (s.at(51)) {
			DynamaxParticles.dust(s.client, s.level, s.feet(), 1.6, 50, s.random);
			s.groundWave(3.4, 0, ASH, WHITE);
			s.burst(s.feet().add(0.0, 0.3, 0.0), 22, 1.8, 0.16F, ASH, GRAY);
		}
		if (s.between(60, 100) && s.age % 3 == 0) {
			double angle = s.age * 0.5;
			Vec3 at = s.headTop().add(Math.cos(angle) * 0.4, 0.45, Math.sin(angle) * 0.4);
			s.pop(MegaParticles.MEGA_STAR, at, 9, 0.12F, WHITE, GOLD);
		}
	}
}
