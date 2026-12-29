package io.github.callmeiang.megaanim.client.camera;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Recorrido propio de cada animación de victoria y de derrota: a diferencia de las tomas de {@link CameraShot}, que valen
 * para todo, este va con los momentos de la animación. Entre dos puntos pasa con suavidad.
 */
final class CameraPath {

	/**
	 * Un punto del recorrido.
	 *
	 * @param tick     tick de la animación
	 * @param angle    desde dónde mira: 0 = de frente, 90 = desde la derecha del jugador
	 * @param pitch    inclinación hacia abajo, en grados; negativa = mira hacia arriba
	 * @param distance distancia en bloques
	 * @param height   altura a la que mira, sobre los pies
	 */
	private record Key(int tick, float angle, float pitch, float distance, float height) {
	}

	private final List<Key> keys;

	private CameraPath(Key... keys) {
		this.keys = List.of(keys);
	}

	private static Key at(int tick, double angle, double pitch, double distance, double height) {
		return new Key(tick, (float) angle, (float) pitch, (float) distance, (float) height);
	}

	/** @param victory para las animaciones sin recorrido propio (las personalizadas), cuál de los dos generales usan */
	static CameraPath of(ResourceLocation animation, boolean victory) {
		return switch (animation.getPath()) {
			case "victory_drill" -> new CameraPath(at(0, 25, 10, 3.6, 1.3), at(26, 10, 14, 2.8, 1.2), at(36, -20, -8, 3.8, 1.8),
					at(66, -32, -16, 6.6, 3.0), at(102, 26, -8, 6.2, 2.7), at(120, 0, 8, 4.0, 1.5));
			case "victory_champion" -> new CameraPath(at(0, 0, 8, 3.8, 1.4), at(35, 30, 0, 4.2, 1.5), at(47, 0, -8, 4.6, 1.9),
					at(104, -35, 4, 4.8, 1.7));
			case "victory_bow" -> new CameraPath(at(0, 35, 8, 3.6, 1.3), at(27, 10, 14, 3.3, 1.1), at(60, -10, 2, 4.0, 1.5),
					at(104, -30, 6, 4.2, 1.4));
			case "victory_jump" -> new CameraPath(at(0, 60, 6, 4.2, 1.3), at(21, 40, 4, 4.0, 1.2), at(31, 10, -8, 5.0, 2.0),
					at(40, 0, -6, 3.8, 1.3), at(98, -14, -3, 4.3, 1.4));
			case "victory_flex" -> new CameraPath(at(0, 0, 6, 3.8, 1.4), at(13, 0, 0, 3.0, 1.4), at(38, 36, 0, 3.2, 1.3),
					at(60, -10, 4, 3.4, 1.4), at(108, -30, 6, 3.8, 1.4));
			case "victory_explosion" -> new CameraPath(at(0, 0, 4, 2.4, 1.5), at(22, 0, 2, 3.2, 1.4), at(48, 0, -3, 4.4, 1.5),
					at(84, 18, -2, 3.7, 1.5), at(110, 28, 5, 4.0, 1.4));
			case "victory_powerup" -> new CameraPath(at(0, 20, 10, 3.6, 1.2), at(44, 0, 3, 2.8, 1.2), at(50, 0, -5, 5.2, 1.7),
					at(109, 50, -3, 5.2, 1.7));
			case "victory_dance" -> new CameraPath(at(0, 0, 6, 4.2, 1.3), at(46, 32, 10, 3.9, 1.3), at(75, -32, 6, 4.2, 1.3),
					at(104, 0, 0, 3.7, 1.4), at(132, 8, 4, 4.0, 1.4));
			case "victory_clap" -> new CameraPath(at(0, 15, 8, 3.2, 1.5), at(60, -10, 4, 2.7, 1.5), at(100, -20, 6, 3.3, 1.5));
			case "victory_dab" -> new CameraPath(at(0, 0, 5, 4.0, 1.4), at(11, 16, 2, 3.3, 1.4), at(23, -16, 2, 3.3, 1.4),
					at(43, 18, -3, 3.4, 1.4), at(99, 0, 6, 4.0, 1.4));
			case "victory_pose" -> new CameraPath(at(0, 40, 4, 3.7, 1.4), at(17, 18, -5, 3.2, 1.4), at(42, 0, 0, 3.8, 1.4),
					at(50, -28, -6, 3.3, 1.5), at(108, -10, 5, 4.0, 1.4));
			case "victory_threat" -> new CameraPath(at(0, 0, 2, 4.0, 1.4), at(36, 8, -2, 3.0, 1.5), at(84, 0, -4, 3.1, 1.4),
					at(114, -20, 6, 4.0, 1.4));
			case "defeat_knees" -> new CameraPath(at(0, 30, 8, 3.8, 1.3), at(37, 48, 14, 3.5, 0.8), at(90, 68, 24, 4.6, 0.8),
					at(120, 40, 14, 4.0, 1.2));
			case "defeat_faint" -> new CameraPath(at(0, 50, 8, 4.0, 1.3), at(33, 68, 18, 4.0, 0.9), at(65, 86, 34, 4.6, 0.8),
					at(92, 60, 26, 5.0, 1.2), at(128, 30, 10, 4.0, 1.3));
			case "defeat_cry" -> new CameraPath(at(0, 0, 6, 3.2, 1.5), at(43, 8, -3, 3.5, 1.5), at(90, -25, 8, 4.4, 1.4),
					at(114, -30, 8, 4.4, 1.4));
			case "defeat_facepalm" -> new CameraPath(at(0, 20, 6, 3.4, 1.5), at(24, 5, 4, 2.7, 1.6), at(68, -10, 6, 3.0, 1.5),
					at(106, -25, 10, 4.0, 1.4));
			case "defeat_tantrum" -> new CameraPath(at(0, 20, 10, 3.8, 1.3), at(43, 0, 4, 3.7, 1.4), at(62, -20, 8, 3.8, 1.3),
					at(106, -30, 6, 3.6, 1.4));
			case "defeat_corner" -> new CameraPath(at(0, 0, 8, 3.8, 1.4), at(28, -45, 12, 4.0, 1.1), at(48, -80, 16, 3.6, 0.8),
					at(104, -115, 22, 4.6, 0.8), at(132, -70, 12, 4.0, 1.2));
			case "defeat_respect" -> new CameraPath(at(0, 30, 8, 3.8, 1.4), at(40, 18, 8, 3.5, 1.2), at(66, 0, 4, 3.1, 1.5),
					at(106, -20, 6, 3.8, 1.4));
			case "defeat_revenge" -> new CameraPath(at(0, 0, 12, 3.5, 1.3), at(41, 12, -2, 3.2, 1.4), at(63, -5, 0, 2.7, 1.5),
					at(87, 0, 4, 3.6, 1.4), at(122, 0, 8, 5.2, 1.6));
			case "defeat_ash" -> new CameraPath(at(0, 20, 8, 3.6, 1.4), at(36, 10, 10, 3.2, 0.9), at(96, -30, 18, 4.6, 1.0),
					at(124, -36, 12, 4.4, 1.2));
			case "defeat_shrug" -> new CameraPath(at(0, 10, 6, 3.4, 1.5), at(45, -10, 4, 3.0, 1.5), at(76, 10, 4, 3.2, 1.5),
					at(106, 20, 6, 3.8, 1.4));
			case "defeat_scream" -> new CameraPath(at(0, 0, 6, 3.0, 1.5), at(31, 10, 6, 3.3, 1.1), at(46, 0, 28, 4.0, 1.2),
					at(93, 0, 48, 6.5, 0.9), at(120, 20, 20, 4.6, 1.0));
			case "defeat_blastoff" -> new CameraPath(at(0, 60, 8, 4.0, 1.3), at(11, 60, 4, 5.0, 1.4), at(24, 68, -14, 8.0, 4.4),
					at(42, 70, -12, 8.0, 4.4), at(54, 60, 14, 4.6, 0.8), at(92, 40, 22, 3.9, 0.7), at(120, 30, 10, 4.0, 1.2));
			default -> victory
					? new CameraPath(at(0, 30, 8, 4.0, 1.4), at(50, 0, 0, 4.0, 1.5), at(120, -40, 6, 4.4, 1.5), at(300, -80, 6, 4.4, 1.5))
					: new CameraPath(at(0, 0, 6, 3.6, 1.4), at(60, 30, 14, 4.0, 1.1), at(120, 55, 22, 4.8, 1.1), at(300, 90, 22, 4.8, 1.1));
		};
	}

	CameraShot.Framing frame(CameraShot.Input in) {
		Key from = keys.getFirst();
		Key to = from;
		for (Key key : keys) {
			to = key;
			if (key.tick() > in.ticks()) {
				break;
			}
			from = key;
		}
		float part = to == from ? 0.0F : Mth.clamp((in.ticks() - from.tick()) / (to.tick() - from.tick()), 0.0F, 1.0F);
		float t = (float) Mth.smoothstep(part);
		return new CameraShot.Framing(in.above(Mth.lerp(t, from.height(), to.height())), in.from(Mth.lerp(t, from.angle(), to.angle())),
				Mth.lerp(t, from.pitch(), to.pitch()), Mth.lerp(t, from.distance(), to.distance()), 0.0F);
	}
}
