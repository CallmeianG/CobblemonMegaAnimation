package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Colores de los efectos de la mega: rosa, violeta, celeste y dorado. RGB de 0 a 1. */
final class MegaColors {

	static final float[] PINK = {1.00F, 0.45F, 0.90F};
	static final float[] VIOLET = {0.72F, 0.45F, 1.00F};
	static final float[] CYAN = {0.45F, 0.90F, 1.00F};
	static final float[] GOLD = {1.00F, 0.85F, 0.40F};
	/** Tonos intensos para las formas grandes ({@link MegaShapeParticle}): los de arriba se ven lavados en grande. */
	static final float[] MAGENTA = {0.95F, 0.15F, 0.90F};
	static final float[] PURPLE = {0.58F, 0.16F, 0.98F};
	static final float[] WHITE = {1.00F, 1.00F, 1.00F};

	private static final float[][] PALETTE = {PINK, VIOLET, CYAN, GOLD};

	private MegaColors() {
	}

	static float[] random(RandomSource random) {
		return PALETTE[random.nextInt(PALETTE.length)];
	}

	/** Color a la altura {@code t} (0 a 1) de un degradado de varios colores repartidos por igual. */
	static float[] gradient(float[][] colors, float t) {
		float position = Mth.clamp(t, 0.0F, 1.0F) * (colors.length - 1);
		int from = Math.min(Mth.floor(position), colors.length - 1);
		int to = Math.min(from + 1, colors.length - 1);
		float mix = position - from;
		return new float[] {
				Mth.lerp(mix, colors[from][0], colors[to][0]),
				Mth.lerp(mix, colors[from][1], colors[to][1]),
				Mth.lerp(mix, colors[from][2], colors[to][2])};
	}

	/**
	 * Color que recorre la paleta en bucle: {@code position} 0 = rosa, 1 = violeta, 2 = celeste, 3 = dorado, 4 = rosa
	 * otra vez; los valores intermedios mezclan los dos vecinos.
	 */
	static float[] cycle(float position) {
		int from = Math.floorMod(Mth.floor(position), PALETTE.length);
		int to = (from + 1) % PALETTE.length;
		float t = position - Mth.floor(position);
		return new float[] {
				Mth.lerp(t, PALETTE[from][0], PALETTE[to][0]),
				Mth.lerp(t, PALETTE[from][1], PALETTE[to][1]),
				Mth.lerp(t, PALETTE[from][2], PALETTE[to][2])};
	}
}
