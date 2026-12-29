package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El 6 y el 7 de la animación de broma: dos números de pixel art que flotan sobre las manos, se juntan en un «67» y
 * saltan en pedazos. Los usan la mega ({@link SixSevenEffects}), la tera ({@link TeraEffects}) y, donde además crecen
 * ({@link GiantSixSeven}), el Dinamax y los movimientos Z.
 *
 * <p>Siempre se lee 67 en pantalla, se mire desde donde se mire: el 6 va sobre la mano que queda a la izquierda de la
 * cámara (si ella cruza al otro lado, los números se cambian de mano), y juntos se colocan según hacia dónde mira.</p>
 */
final class SixSevenDigits {

	/** Una mano llega arriba cada {@value #BEAT_TICKS} ticks: primero la derecha, luego la izquierda... */
	static final int FIRST_BEAT = 10;
	static final int BEAT_TICKS = 6;
	static final int LAST_BEAT = 34;
	/** Los números aparecen con las manos ya delante. */
	static final int APPEAR = 6;

	private static final double ABOVE_HAND = 0.34;
	private static final float HELD_SIZE = 0.25F;
	/** Cuánto crece el número de la mano de arriba y encoge el de la de abajo. */
	private static final float BOUNCE = 0.35F;
	private static final int GROW_TICKS = 5;
	private static final double SWAP_MARGIN = 0.2;
	private static final int SWAP_TICKS = 6;

	private final float[] sixColor;
	private final float[] sevenColor;
	private MegaDotParticle six;
	private MegaDotParticle seven;
	/** Si al 6 le toca la mano derecha (cámara delante) o la izquierda (cámara detrás). */
	private boolean sixOnRight;
	/** Dónde va ahora el 6: 0 = mano izquierda, 1 = derecha; entre medias, cambiando de mano. */
	private float sixSide;
	private int age;

	SixSevenDigits(float[] sixColor, float[] sevenColor) {
		this.sixColor = sixColor;
		this.sevenColor = sevenColor;
	}

	/** Uno sobre cada mano; el de la mano más alta se ve más grande. */
	void overHands(Minecraft client, Vec3 rightHand, Vec3 leftHand) {
		overHands(client, rightHand, leftHand, 1.0F);
	}

	/** @param scale tamaño; al crecer se separan de las manos y entre sí, también con la cámara de perfil, para no taparse */
	void overHands(Minecraft client, Vec3 rightHand, Vec3 leftHand, float scale) {
		Vec3 apart = cameraRight(client).scale((scale - 1.0F) * HELD_SIZE * 0.8);
		double above = ABOVE_HAND + (scale - 1.0F) * HELD_SIZE;
		// Con la cámara de perfil casi no hay izquierda ni derecha: se quedan como están hasta que cruza de verdad.
		double facing = cameraRight(client).dot(rightHand.subtract(leftHand).multiply(1.0, 0.0, 1.0).normalize());
		if (age == 0 || Math.abs(facing) > SWAP_MARGIN) {
			sixOnRight = facing < 0.0;
		}
		float side = sixOnRight ? 1.0F : 0.0F;
		sixSide = age == 0 ? side : sixSide + Math.clamp(side - sixSide, -1.0F / SWAP_TICKS, 1.0F / SWAP_TICKS);
		// Al cambiar de mano, uno pasa por encima y el otro por debajo.
		double hop = Math.sin(sixSide * Math.PI) * 0.3;
		float lead = (float) Math.clamp((rightHand.y - leftHand.y) / 0.45, -1.0, 1.0);
		Vec3 right = OrbEffect.towardsCamera(client, rightHand.add(0.0, above, 0.0));
		Vec3 left = OrbEffect.towardsCamera(client, leftHand.add(0.0, above, 0.0));
		float rightSize = HELD_SIZE * scale * (1.0F + BOUNCE * lead);
		float leftSize = HELD_SIZE * scale * (1.0F - BOUNCE * lead);
		place(client, left.lerp(right, sixSide).add(0.0, hop, 0.0).subtract(apart),
				right.lerp(left, sixSide).add(0.0, -hop, 0.0).add(apart),
				Mth.lerp(sixSide, leftSize, rightSize), Mth.lerp(sixSide, rightSize, leftSize));
	}

	/**
	 * Formando el «67».
	 *
	 * @param from  dónde estaba cada uno, o {@code null} para tomarlo de donde están
	 * @param along 0 = donde estaban, 1 = juntos en {@code center}
	 */
	void together(Minecraft client, Vec3[] from, Vec3 center, float size, float along) {
		Vec3 half = cameraRight(client).scale(size * 0.55);
		Vec3 sixAt = center.subtract(half);
		Vec3 sevenAt = center.add(half);
		if (from != null) {
			sixAt = from[0].lerp(sixAt, along);
			sevenAt = from[1].lerp(sevenAt, along);
		}
		place(client, sixAt, sevenAt, size, size);
	}

	/** «67» ya formado que sigue el gesto: uno sube mientras el otro baja. */
	void bobbing(Minecraft client, Vec3 center, float size, float phase) {
		Vec3 half = cameraRight(client).scale(size * 0.55);
		double lift = Math.sin(phase) * size * 0.28;
		place(client, center.subtract(half).add(0.0, lift, 0.0), center.add(half).add(0.0, -lift, 0.0), size, size);
	}

	/** @return dónde están ahora el 6 y el 7, o {@code null} si no han aparecido */
	Vec3[] positions() {
		return six == null || seven == null ? null : new Vec3[] {six.position(), seven.position()};
	}

	private void place(Minecraft client, Vec3 sixAt, Vec3 sevenAt, float sixSize, float sevenSize) {
		if (age++ == 0) {
			six = OrbEffect.spawn(client, MegaParticles.DIGIT_SIX, sixAt);
			seven = OrbEffect.spawn(client, MegaParticles.DIGIT_SEVEN, sevenAt);
		}
		float grown = Math.min(1.0F, (float) age / GROW_TICKS);
		put(six, sixAt, sixColor, sixSize * grown);
		put(seven, sevenAt, sevenColor, sevenSize * grown);
	}

	private static void put(MegaDotParticle digit, Vec3 at, float[] color, float size) {
		if (digit != null) {
			digit.place(at.x, at.y, at.z);
			digit.look(color[0], color[1], color[2], size, 1.0F);
		}
	}

	/** Se apagan donde están. */
	void drop() {
		for (MegaDotParticle digit : new MegaDotParticle[] {six, seven}) {
			if (digit != null) {
				digit.dismiss(5, 0.0, 0.0, 0.0);
			}
		}
		six = null;
		seven = null;
	}

	/** Si en este tick una mano llega arriba, de su número saltan chispas y una copia pequeña. */
	void beat(Minecraft client, int tick, RandomSource random) {
		Vec3[] at = positions();
		if (tick < FIRST_BEAT || tick > LAST_BEAT || (tick - FIRST_BEAT) % BEAT_TICKS != 0 || at == null) {
			return;
		}
		boolean rightUp = (tick - FIRST_BEAT) / BEAT_TICKS % 2 == 0;
		boolean isSix = rightUp == sixOnRight;
		Vec3 from = at[isSix ? 0 : 1];
		float[] color = isSix ? sixColor : sevenColor;
		fly(client, isSix, from, new Vec3((random.nextDouble() - 0.5) * 0.06, 0.16, (random.nextDouble() - 0.5) * 0.06),
				0.12F, 16);
		for (int i = 0; i < 7; i++) {
			Vec3 out = randomDirection(random).scale(0.1 + random.nextDouble() * 0.06);
			MegaShapeParticle star = MegaShapeParticle.spawn(client, MegaParticles.MEGA_STAR, from, out);
			if (star != null) {
				star.colors(MegaColors.WHITE, color).shape(10 + random.nextInt(5), 0.07F, 0.1F, 0.4F);
			}
		}
	}

	/** Confeti de seises y sietes en todas direcciones. */
	void confetti(Minecraft client, Vec3 center, int count, double speed, RandomSource random) {
		for (int i = 0; i < count; i++) {
			Vec3 out = randomDirection(random);
			fly(client, i % 2 == 0, center, new Vec3(out.x, Math.abs(out.y) + 0.25, out.z).scale(speed * (0.6 + random.nextDouble() * 0.7)),
					0.1F + random.nextFloat() * 0.09F, 22 + random.nextInt(12));
		}
	}

	private void fly(Minecraft client, boolean isSix, Vec3 from, Vec3 velocity, float size, int ticks) {
		SimpleParticleType type = isSix ? MegaParticles.DIGIT_SIX : MegaParticles.DIGIT_SEVEN;
		MegaDotParticle digit = OrbEffect.spawn(client, type, from);
		if (digit != null) {
			float[] color = isSix ? sixColor : sevenColor;
			digit.look(color[0], color[1], color[2], size, 1.0F);
			digit.dismiss(ticks, velocity.x, velocity.y, velocity.z);
		}
	}

	private static Vec3 randomDirection(RandomSource random) {
		return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
	}

	/** Derecha de la pantalla, en horizontal. */
	static Vec3 cameraRight(Minecraft client) {
		Vector3f left = client.gameRenderer.getMainCamera().getLeftVector();
		return new Vec3(-left.x, 0.0, -left.z).normalize();
	}
}
