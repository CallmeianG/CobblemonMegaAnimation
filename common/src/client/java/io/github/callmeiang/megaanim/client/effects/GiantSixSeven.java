package io.github.callmeiang.megaanim.client.effects;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Broma del 67 en el Dinamax y los movimientos Z: los números crecen con cada bote, se juntan en un «67» gigante sobre la
 * cabeza, se lanza y se queda botando sobre el Pokémon.
 */
final class GiantSixSeven {

	/** Tamaño del «67» sobre la cabeza y ya lanzado (medio ancho de cada número), en bloques. */
	private static final float HELD = 0.72F;
	private static final float THROWN = 0.8F;
	/** Cuánto queda por encima de las manos, para que no lo tape el cuerpo. */
	private static final double ABOVE = 0.55;
	/** Lo que tarda en subir a la cabeza del Pokémon tras darle. */
	private static final int CROWN_TICKS = 10;

	private final SixSevenDigits digits;
	private final int appear;
	private final int joined;
	private final int flash;
	private final int release;
	private final int hit;
	/** Dónde estaban el 6 y el 7 al empezar a moverse hacia otro sitio. */
	private Vec3[] from;

	/**
	 * @param appear  tick en que salen los números; los botes van detrás
	 * @param flash   tick en que ya están juntos sobre la cabeza
	 * @param release sale hacia el Pokémon
	 * @param hit     le da
	 */
	GiantSixSeven(float[] sixColor, float[] sevenColor, int appear, int flash, int release, int hit) {
		this.digits = new SixSevenDigits(sixColor, sevenColor);
		this.appear = appear;
		this.joined = appear + SixSevenDigits.LAST_BEAT - SixSevenDigits.APPEAR + 2;
		this.flash = flash;
		this.release = release;
		this.hit = hit;
	}

	/**
	 * Entre {@code appear} y {@code release}.
	 *
	 * @param center entre las dos manos
	 * @param right  mano derecha, o {@code null} si no se sabe
	 */
	void held(Minecraft client, int age, Vec3 center, Vec3 right, Vec3 left, boolean particles, RandomSource random) {
		int beatTick = age - appear + SixSevenDigits.APPEAR - 2;
		if (beatTick <= SixSevenDigits.LAST_BEAT) {
			if (right != null && left != null) {
				// Salen del centro.
				double out = Math.min(1.0, 0.2 + (age - appear) / 6.0);
				float grown = Math.max(0.0F, (float) (beatTick - SixSevenDigits.FIRST_BEAT) / (SixSevenDigits.LAST_BEAT - SixSevenDigits.FIRST_BEAT));
				digits.overHands(client, center.lerp(right, out), center.lerp(left, out), 1.0F + grown * 1.2F);
				if (particles) {
					digits.beat(client, beatTick, random);
				}
			}
			from = digits.positions();
			return;
		}
		float along = Math.min(1.0F, (float) (age - joined) / (flash - joined));
		Vec3 at = OrbEffect.towardsCamera(client, center.add(0.0, along * ABOVE, 0.0));
		if (along < 1.0F) {
			digits.together(client, from, at, Mth.lerp(along, 0.45F, HELD), along * along);
		} else {
			digits.bobbing(client, at, HELD, (age - flash) * 0.6F);
		}
		if (age == flash && particles) {
			digits.confetti(client, center, 18, 0.3, random);
		}
	}

	/** En el aire, en {@code at}. */
	void thrown(Minecraft client, int age, Vec3 at) {
		// Por delante de la estela: tiene que leerse.
		float ahead = Math.min(1.0F, (age - release) / 5.0F);
		digits.together(client, null, OrbEffect.towardsCamera(client, at.add(0.0, (1.0F - ahead) * ABOVE, 0.0),
				Mth.lerp(ahead, OrbEffect.CAMERA_PULL, 1.2)), Mth.lerp(ahead, HELD, THROWN), 1.0F);
		from = digits.positions();
	}

	/** Rebota en el Pokémon y se queda botando sobre su cabeza, aunque crezca. */
	void crown(Minecraft client, int age, Vec3 impact, Vec3 feet, double height, RandomSource random) {
		int since = age - hit;
		if (since == 0) {
			digits.confetti(client, impact, 40, 0.5, random);
		}
		float size = THROWN + (float) height * 0.09F;
		Vec3 top = feet.add(0.0, height * 1.1 + size * 1.3, 0.0);
		if (since < CROWN_TICKS) {
			float along = (float) since / CROWN_TICKS;
			digits.together(client, from, top, size, 1.0F - (1.0F - along) * (1.0F - along));
		} else {
			digits.bobbing(client, top, size, (float) (Math.PI * (since - CROWN_TICKS) / SixSevenDigits.BEAT_TICKS));
		}
	}

	void drop() {
		digits.drop();
	}
}
