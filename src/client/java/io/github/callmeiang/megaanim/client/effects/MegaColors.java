package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Colores de los efectos de la mega: rosa, violeta, celeste y dorado. RGB de 0 a 1. */
final class MegaColors {

	static final float[] PINK = {1.00F, 0.45F, 0.90F};
	static final float[] VIOLET = {0.72F, 0.45F, 1.00F};
	static final float[] CYAN = {0.45F, 0.90F, 1.00F};
	static final float[] GOLD = {1.00F, 0.85F, 0.40F};

	private static final float[][] PALETTE = {PINK, VIOLET, CYAN, GOLD};

	private MegaColors() {
	}

	static float[] random(RandomSource random) {
		return PALETTE[random.nextInt(PALETTE.length)];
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
