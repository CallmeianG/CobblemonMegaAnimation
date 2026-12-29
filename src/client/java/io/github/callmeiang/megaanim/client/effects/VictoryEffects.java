package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Guion de los efectos de cada victoria. Los ticks son los de su animación. */
final class VictoryEffects {

	static final String DRILL = "victory_drill";

	private static final float[] WHITE = MegaColors.WHITE;
	private static final float[] GOLD = {1.0F, 0.8F, 0.22F};
	private static final float[] ORANGE = {1.0F, 0.5F, 0.12F};
	private static final float[] RED = {0.95F, 0.12F, 0.15F};
	private static final float[] DARK_RED = {0.42F, 0.02F, 0.08F};
	private static final float[] BLUE = {0.3F, 0.65F, 1.0F};
	private static final float[] CYAN = {0.35F, 0.95F, 1.0F};
	private static final float[] PINK = {1.0F, 0.45F, 0.75F};
	private static final float[] VIOLET = {0.66F, 0.25F, 0.98F};
	private static final float[] INDIGO = {0.25F, 0.08F, 0.55F};
	private static final float[] GREEN = {0.35F, 0.95F, 0.4F};
	private static final float[][] DISCO = {PINK, CYAN, GOLD, GREEN, VIOLET};

	private VictoryEffects() {
	}

	static void tick(BattleEndEffects.Scene s) {
		switch (s.name) {
			case DRILL -> drill(s);
			case "victory_champion" -> champion(s);
			case "victory_bow" -> bow(s);
			case "victory_jump" -> jump(s);
			case "victory_flex" -> flex(s);
			case "victory_explosion" -> explosion(s);
			case "victory_powerup" -> powerUp(s);
			case "victory_dance" -> dance(s);
			case "victory_clap" -> clap(s);
			case "victory_dab" -> dab(s);
			case "victory_pose" -> pose(s);
			case "victory_threat" -> threat(s);
			default -> custom(s);
		}
	}

	/** Energía en espiral que sube del suelo al puño; allí gira el taladro ({@link DrillEffect}) hasta que despega. */
	private static void drill(BattleEndEffects.Scene s) {
		if (s.between(6, DrillEffect.LAUNCH)) {
			Vec3 feet = s.feet();
			double grown = Mth.clamp((s.age - 6) / 40.0, 0.25, 1.0);
			for (int strand = 0; strand < 3; strand++) {
				double start = s.age * 0.4 + Math.PI * 2.0 * strand / 3.0;
				s.shape(strand == 0 ? MegaParticles.MEGA_STAR : MegaParticles.MEGA_FLASH, 16, strand == 0 ? 0.13F : 0.08F, life -> {
					double angle = start + life * 4.0;
					double out = 1.15 - 0.45 * life;
					return feet.add(Math.cos(angle) * out, 0.1 + life * 2.4 * grown, Math.sin(angle) * out);
				}, WHITE, DrillEffect.GREEN, DrillEffect.LIME);
			}
		}
		if (s.at(33)) {
			s.groundWave(3.0, 26, DrillEffect.GREEN, DrillEffect.LIME);
			s.burst(s.rightHand(), 26, 1.6, 0.14F, DrillEffect.GREEN, DrillEffect.LIME);
			s.ring(s.rightHand(), 1.8, 0.1F, DrillEffect.GREEN);
		}
		if (s.at(DrillEffect.GROWN)) {
			s.ring(s.rightHand().add(0.0, 1.8, 0.0), 2.8, 0.13F, DrillEffect.LIME, DrillEffect.GREEN);
			s.groundWave(3.6, 20, DrillEffect.GREEN);
		}
		if (s.every(4, DrillEffect.GROWN - 10, DrillEffect.LAUNCH)) {
			Vec3 hand = s.rightHand().add(0.0, 0.3, 0.0);
			Vec3 loose = hand.add(s.spread(1.6), 1.0 + s.random.nextDouble() * 2.4, s.spread(1.6));
			s.bolts.bolt(() -> hand, () -> loose, 0.05F, 4, DrillEffect.LIME, s.random);
		}
		if (s.at(DrillEffect.LAUNCH)) {
			Vec3 hand = s.rightHand();
			s.burst(hand, 34, 2.4, 0.16F, DrillEffect.GREEN, DrillEffect.LIME, WHITE);
			s.ring(hand, 2.6, 0.12F, DrillEffect.GREEN);
			s.bolts.beam(() -> hand, () -> hand.add(0.0, 40.0, 0.0), 0.35F, 22, DrillEffect.GREEN);
		}
	}

	private static void champion(BattleEndEffects.Scene s) {
		if (s.at(11) || s.at(25)) {
			s.burst(s.at(11) ? s.rightHand() : s.leftHand(), 14, 1.0, 0.1F, GOLD, ORANGE);
		}
		if (s.at(47)) {
			s.groundWave(2.6, 22, GOLD, ORANGE);
		}
		if (s.at(41) || s.at(58) || s.at(78)) {
			s.confetti(s.near(-1.8, 0.2, 0.4), 34, 1.5, 1.7);
			s.confetti(s.near(1.8, 0.2, 0.4), 34, 1.5, 1.7);
		}
		if (s.every(11, 44, 92)) {
			int turn = (s.age - 44) / 11;
			s.firework(s.near(turn % 2 == 0 ? -2.0 : 2.0, 0.6, -1.8 - s.random.nextDouble()), 2.6 + s.random.nextDouble() * 1.2, DISCO[turn % DISCO.length]);
		}
	}

	/** Foco, pétalos y una lluvia de estrellas, como en un escenario. */
	private static void bow(BattleEndEffects.Scene s) {
		if (s.every(2, 6, 92)) {
			double angle = s.random.nextDouble() * Math.PI * 2.0;
			Vec3 top = s.near(0.0, 3.4, 0.0).add(Math.cos(angle) * 1.5, 0.0, Math.sin(angle) * 1.5);
			double wave = s.random.nextDouble() * 6.0;
			s.shape(MegaParticles.CONFETTI, 50, 0.08F, life -> top.add(Math.sin(wave + life * 9.0) * 0.4, -3.3 * life, Math.cos(wave + life * 7.0) * 0.4),
					PINK, RED, PINK);
		}
		if (s.at(16) || s.at(63)) {
			s.burst(s.rightHand(), 16, 0.9, 0.1F, GOLD, WHITE);
		}
		if (s.at(63)) {
			s.burst(s.leftHand(), 16, 0.9, 0.1F, GOLD, WHITE);
			s.confetti(s.near(0.0, 0.4, 0.8), 40, 1.4, 1.8);
		}
	}

	private static void jump(BattleEndEffects.Scene s) {
		if (s.between(24, 37)) {
			for (Vec3 hand : new Vec3[] {s.rightHand(), s.leftHand()}) {
				s.shape(MegaParticles.MEGA_FLASH, 10, 0.12F, life -> hand, WHITE, CYAN, BLUE);
			}
		}
		if (s.at(24)) {
			DynamaxParticles.dust(s.client, s.level, s.feet(), 0.7, 14, s.random);
		}
		if (s.at(38)) {
			s.groundWave(4.2, 46, GOLD, WHITE, ORANGE);
			s.ring(s.chest(), 2.6, 0.13F, GOLD, WHITE);
			for (int i = 0; i < 7; i++) {
				double angle = Math.PI * 2.0 * i / 7.0;
				Vec3 from = s.feet().add(0.0, 0.15, 0.0);
				Vec3 to = from.add(Math.cos(angle) * 3.2, 0.1, Math.sin(angle) * 3.2);
				s.bolts.bolt(() -> from, () -> to, 0.07F, 9, GOLD, s.random);
			}
		}
		if (s.at(46)) {
			s.confetti(s.near(0.0, 0.4, -1.0), 50, 2.0, 2.4);
		}
		if (s.every(12, 48, 82)) {
			s.firework(s.near(s.spread(2.4), 0.6, -2.2), 2.8, GOLD);
		}
	}

	private static void flex(BattleEndEffects.Scene s) {
		if (s.at(13) || s.at(25) || s.at(40) || s.at(60)) {
			for (Vec3 hand : new Vec3[] {s.rightHand(), s.leftHand()}) {
				s.pop(MegaParticles.MEGA_STAR, hand, 14, 0.3F, WHITE, GOLD);
				s.burst(hand, 8, 0.6, 0.07F, GOLD, WHITE);
			}
			s.groundWave(1.6, 8, GOLD);
		}
		if (s.every(5, 13, 94)) {
			Vec3 at = s.chest().add(s.spread(0.8), s.spread(0.8), s.spread(0.5));
			s.pop(MegaParticles.MEGA_STAR, at, 12, 0.14F, WHITE, GOLD);
		}
		if (s.at(70)) {
			s.vanilla(ParticleTypes.HEART, s.rightHand().add(0.0, 0.3, 0.0), 0.0, 0.1, 0.0);
		}
	}

	/** Todo salta por los aires detrás de él. */
	private static void explosion(BattleEndEffects.Scene s) {
		if (s.at(15)) {
			s.pop(MegaParticles.MEGA_STAR, s.joint(ActivatorAnchor.LEFT_EYE), 12, 0.22F, WHITE, CYAN);
		}
		if (s.at(41) || s.at(47) || s.at(54)) {
			Vec3 center = s.near(s.at(41) ? 0.0 : s.at(47) ? -2.4 : 2.4, 0.9, -4.0);
			boolean big = s.at(41);
			for (int i = 0; i < (big ? 70 : 34); i++) {
				Vec3 out = DynamaxParticles.direction(s.random);
				double reach = (big ? 2.8 : 1.7) * (0.4 + s.random.nextDouble() * 0.7);
				s.shape(MegaParticles.MEGA_BUBBLE, 20 + s.random.nextInt(16), big ? 0.5F : 0.32F, life ->
						center.add(out.x * reach * DynamaxParticles.slowing(life), Math.abs(out.y) * reach * DynamaxParticles.slowing(life) + life * 0.9,
								out.z * reach * DynamaxParticles.slowing(life)), WHITE, GOLD, ORANGE, RED, new float[] {0.2F, 0.18F, 0.18F});
			}
			s.ring(center, big ? 4.2 : 2.4, 0.18F, ORANGE, GOLD);
			for (int i = 0; i < 6; i++) {
				s.vanilla(ParticleTypes.LAVA, center, 0.0, 0.0, 0.0);
			}
		}
		if (s.every(2, 43, 96)) {
			Vec3 ember = s.near(s.spread(3.4), 0.2 + s.random.nextDouble() * 1.4, -1.0 - s.random.nextDouble() * 3.0);
			double drift = s.spread(0.7);
			s.shape(MegaParticles.MEGA_FLASH, 34, 0.05F, life -> ember.add(drift * life, life * 1.8, 0.0), GOLD, ORANGE, RED);
			s.vanilla(ParticleTypes.CAMPFIRE_COSY_SMOKE, s.near(s.spread(3.0), 0.4, -4.2), 0.0, 0.06, 0.0);
		}
	}

	private static void powerUp(BattleEndEffects.Scene s) {
		if (s.between(10, 47)) {
			// Piedrecillas y chispas que suben, cada vez más.
			s.aura(1 + (s.age - 10) / 9, 0.9 + (s.age - 10) * 0.02, 0.1F, WHITE, GOLD, ORANGE);
			if (s.age % 6 == 0) {
				DynamaxParticles.dust(s.client, s.level, s.feet(), 1.2, 6, s.random);
			}
		}
		if (s.at(47)) {
			s.groundWave(4.4, 50, GOLD, WHITE, ORANGE);
			s.burst(s.chest(), 50, 3.2, 0.2F, GOLD, WHITE, ORANGE);
			s.ring(s.chest(), 3.6, 0.16F, GOLD, WHITE);
		}
		if (s.between(47, 92)) {
			s.aura(13, 3.1, 0.24F, WHITE, GOLD, GOLD, ORANGE);
			if (s.age % 4 == 0) {
				Vec3 low = s.near(s.spread(0.9), 0.2 + s.random.nextDouble(), s.spread(0.9));
				Vec3 high = s.near(s.spread(0.9), 1.0 + s.random.nextDouble() * 1.2, s.spread(0.9));
				s.bolts.bolt(() -> low, () -> high, 0.045F, 4, CYAN, s.random);
			}
		}
	}

	/** Pista de baile: casillas de colores en el suelo, focos y notas. */
	private static void dance(BattleEndEffects.Scene s) {
		int beat = s.age / 7;
		if (s.every(7, 0, 118)) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					Vec3 tile = s.near(x * 0.75, 0.2, z * 0.75);
					float[] color = DISCO[Math.floorMod(x * 2 + z + beat, DISCO.length)];
					s.shape(MegaParticles.MEGA_FLASH, 7, 0.17F, life -> tile, color);
				}
			}
			Vec3 note = s.headTop().add(s.spread(0.9), 0.1, s.spread(0.5));
			s.vanilla(ParticleTypes.NOTE, note, s.random.nextDouble(), 0.0, 0.0);
		}
		if (s.every(14, 7, 112)) {
			for (int i = 0; i < 4; i++) {
				double angle = Math.PI * 0.5 * i + beat * 0.6;
				Vec3 top = s.near(0.0, 4.2, 0.0);
				Vec3 low = s.feet().add(Math.cos(angle) * 2.0, 0.05, Math.sin(angle) * 2.0);
				s.bolts.beam(() -> top, () -> low, 0.07F, 13, DISCO[(i + beat) % DISCO.length]);
			}
		}
		if (s.at(104)) {
			s.burst(s.rightHand(), 28, 1.8, 0.14F, DISCO);
			s.confetti(s.near(0.0, 0.4, -0.8), 50, 1.8, 2.2);
		}
	}

	/** Tan desganado que solo sale una chispa por palmada. */
	private static void clap(BattleEndEffects.Scene s) {
		if (s.every(11, 16, 50)) {
			Vec3 between = s.rightHand().lerp(s.leftHand(), 0.5);
			s.pop(MegaParticles.MEGA_STAR, between.add(0.0, 0.2, 0.0), 12, 0.16F, WHITE, GOLD);
			s.confetti(between, 3, 0.3, 0.5);
		}
		if (s.at(72)) {
			s.confetti(s.near(0.0, 2.6, 0.2), 6, 0.1, 0.5);
			s.pop(MegaParticles.MEGA_STAR, s.joint(ActivatorAnchor.RIGHT_EYE), 14, 0.2F, WHITE, CYAN);
		}
	}

	private static void dab(BattleEndEffects.Scene s) {
		boolean right = s.at(12) || s.at(34);
		if (!right && !s.at(24) && !s.at(44)) {
			return;
		}
		// La mano estirada es la izquierda cuando la cabeza se esconde en el codo derecho.
		Vec3 hand = right ? s.leftHand() : s.rightHand();
		Vec3 other = right ? s.rightHand() : s.leftHand();
		Vec3 beyond = hand.add(hand.subtract(other).normalize().scale(2.4));
		float[] color = DISCO[s.age / 11 % DISCO.length];
		s.bolts.beam(() -> hand, () -> beyond, 0.12F, 9, color);
		s.bolts.bolt(() -> hand, () -> beyond.add(0.0, 0.5, 0.0), 0.06F, 8, color, s.random);
		s.burst(hand, s.at(44) ? 36 : 16, s.at(44) ? 2.2 : 1.2, 0.13F, color, WHITE);
		s.groundWave(s.at(44) ? 3.0 : 1.6, s.at(44) ? 24 : 6, color);
		if (s.at(44)) {
			s.ring(s.chest(), 2.4, 0.12F, DISCO);
		}
	}

	private static void pose(BattleEndEffects.Scene s) {
		if (s.between(9, 100)) {
			s.aura(5, 2.6, 0.17F, PINK, VIOLET, VIOLET, INDIGO);
		}
		if (s.at(11) || s.at(50)) {
			s.ring(s.chest(), 2.8, 0.12F, GOLD, VIOLET);
			s.groundWave(2.4, 10, VIOLET, INDIGO);
			// Líneas de impacto, como en una viñeta.
			Vec3 center = s.chest();
			for (int i = 0; i < 12; i++) {
				Vec3 out = DynamaxParticles.direction(s.random);
				Vec3 from = center.add(out.scale(1.5));
				Vec3 to = center.add(out.scale(2.9));
				s.bolts.beam(() -> from, () -> to, 0.06F, 9, i % 2 == 0 ? GOLD : VIOLET);
			}
		}
		if (s.at(18) || s.at(58)) {
			s.pop(MegaParticles.MEGA_STAR, s.joint(s.at(18) ? ActivatorAnchor.RIGHT_EYE : ActivatorAnchor.LEFT_EYE), 14, 0.28F, WHITE, GOLD);
		}
	}

	private static void threat(BattleEndEffects.Scene s) {
		if (s.between(6, 106)) {
			s.aura(s.age < 36 ? 3 : 7, s.age < 36 ? 1.4 : 2.4, 0.16F, RED, DARK_RED, DARK_RED);
			if (s.age % 5 == 0) {
				s.vanilla(ParticleTypes.LARGE_SMOKE, s.near(s.spread(0.8), 0.1, s.spread(0.8)), 0.0, 0.02, 0.0);
			}
		}
		if (s.at(37)) {
			s.groundWave(3.0, 24, RED, DARK_RED);
			s.ring(s.rightHand(), 1.1, 0.08F, RED);
		}
		if (s.at(20) || s.at(94)) {
			for (ActivatorAnchor eye : new ActivatorAnchor[] {ActivatorAnchor.RIGHT_EYE, ActivatorAnchor.LEFT_EYE}) {
				s.pop(MegaParticles.MEGA_STAR, s.joint(eye), 16, 0.2F, WHITE, RED);
			}
		}
	}

	/** Las personalizadas: papelillos y unos cohetes. */
	private static void custom(BattleEndEffects.Scene s) {
		if (s.age % 40 == 10) {
			s.confetti(s.near(-1.6, 0.2, 0.0), 24, 1.5, 1.5);
			s.confetti(s.near(1.6, 0.2, 0.0), 24, 1.5, 1.5);
		}
		if (s.age % 30 == 20) {
			s.firework(s.near(s.spread(2.4), 0.6, -2.2), 3.0, DISCO[s.age / 30 % DISCO.length]);
		}
	}
}
