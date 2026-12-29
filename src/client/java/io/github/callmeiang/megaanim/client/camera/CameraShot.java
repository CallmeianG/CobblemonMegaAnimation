package io.github.callmeiang.megaanim.client.camera;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * Tomas de la cámara cinemática. Cada una dice, en cada fotograma, a qué punto mira la cámara, desde qué ángulo y a
 * qué distancia ({@link Framing}); {@link CinematicCamera} la ajusta y {@code CameraMixin} la coloca.
 *
 * <p>Todas tienen dos encuadres y pasan de uno a otro con {@link Input#finale}:</p>
 * <ul>
 *   <li><b>Carga</b> (0): cerca del jugador. Nunca se para: se mece despacio, porque la espera no dura siempre lo
 *       mismo.</li>
 *   <li><b>Final</b> (1): se aleja y sube, para que quepan de los pies del jugador al símbolo de la mega.</li>
 * </ul>
 *
 * <p>Los ángulos son los de Minecraft: yaw 0 mira hacia +Z (sur) y 90 hacia -X (oeste); pitch positivo mira hacia
 * abajo. {@code startYaw} es hacia dónde miraba el jugador al empezar: se fija al principio para que la toma no tiemble
 * si el jugador gira. Las distancias están pensadas para un campo de visión de 70.</p>
 *
 * <p>El nombre de cada constante, en minúsculas, es su valor en {@code config/megaanim-client.json5} y la última parte
 * de sus claves de traducción: no se debe cambiar.</p>
 */
public enum CameraShot {

	/**
	 * Gira despacio delante del jugador, de un lado a otro. Si tiene al Pokémon delante, gira por el costado para no
	 * chocar con él.
	 */
	ORBIT {
		@Override
		Framing frame(Input in) {
			float angle = in.pokemonAhead()
					? in.side() * (in.closeToFront() ? 54.0F + 5.0F * swing(in.ticks(), 90.0F) : 68.0F + 28.0F * swing(in.ticks(), 150.0F))
					: in.side() * 55.0F * swing(in.ticks(), 170.0F);
			float arrive = 1.0F - Math.min(1.0F, in.ticks() / 30.0F);
			float distance = Mth.lerp(in.finale(), 3.5F, 4.7F) + 1.2F * arrive * arrive;
			return new Framing(in.above(Mth.lerp(in.finale(), 1.35F, 2.15F)), in.from(angle),
					Mth.lerp(in.finale(), 10.0F, 4.0F), distance, 0.0F);
		}
	},

	/** Desde lo alto, en diagonal: se ven el anillo del suelo y las hélices, y el símbolo no tapa al jugador. */
	TOP {
		@Override
		Framing frame(Input in) {
			float angle = in.side() * (35.0F + 18.0F * swing(in.ticks(), 160.0F));
			return new Framing(in.above(Mth.lerp(in.finale(), 1.0F, 2.0F)), in.from(angle),
					Mth.lerp(in.finale(), 50.0F, 34.0F), Mth.lerp(in.finale(), 4.4F, 5.3F), 0.0F);
		}
	},

	/** Plano corto en diagonal que se acerca poco a poco; al final se aleja mirando hacia arriba. */
	SIDE {
		@Override
		Framing frame(Input in) {
			float angle = in.side() * (52.0F + 7.0F * swing(in.ticks(), 140.0F));
			float near = 2.6F + 0.7F * (float) Math.exp(-in.ticks() / 50.0F);
			return new Framing(in.above(Mth.lerp(in.finale(), 1.4F, 2.2F)), in.from(angle),
					Mth.lerp(in.finale(), 14.0F, -5.0F), Mth.lerp(in.finale(), near, 4.5F), 0.0F);
		}
	},

	/** Por detrás del jugador, sobre su hombro, mirando hacia su Pokémon (o hacia delante si no lo encuentra). */
	BEHIND {
		@Override
		Framing frame(Input in) {
			float yaw = in.startYaw();
			if (in.pokemon() != null) {
				Vec3 toPokemon = in.pokemon().subtract(in.feet());
				if (toPokemon.horizontalDistanceSqr() > 0.25) {
					yaw = yawOf(toPokemon.x, toPokemon.z);
				}
			}
			yaw += 5.0F * swing(in.ticks(), 150.0F);
			return new Framing(in.above(Mth.lerp(in.finale(), 1.5F, 2.2F)), yaw, Mth.lerp(in.finale(), 9.0F, 4.0F),
					Mth.lerp(in.finale(), 3.1F, 4.6F), in.side() * Mth.lerp(in.finale(), 0.95F, 0.6F));
		}
	},

	/**
	 * Plano general de lado: entran el jugador y su Pokémon a la vez, lo más cerca que se puede sin cortar a ninguno,
	 * para ver la animación y la transformación de Mega Showdown juntas. Si no encuentra al Pokémon, supone que está
	 * unos bloques delante del jugador.
	 */
	OVERVIEW {
		@Override
		Framing frame(Input in) {
			Vec3 feet = in.feet();
			Vec3 pokemon = in.pokemon() != null ? in.pokemon()
					: feet.add(Vec3.directionFromRotation(0.0F, in.startYaw()).scale(4.0));
			Vec3 between = pokemon.subtract(feet);
			double separation = Math.sqrt(between.horizontalDistanceSqr());
			float line = separation < 0.5 ? in.startYaw() + 90.0F : yawOf(between.x, between.z);
			float yaw = line - 90.0F * in.side() + 8.0F * swing(in.ticks(), 160.0F);

			double body = Math.max(1.0, in.pokemonWidth());
			double halfWidth = separation / 2.0 + body / 2.0 + 0.8;
			double lowest = Math.min(0.0, between.y);
			double highest = Math.max(Mth.lerp(in.finale(), 2.6F, 4.3F), between.y + in.pokemonHeight() + 0.5);
			double halfHeight = (highest - lowest) / 2.0 + 0.3;
			// 1,15 y 0,65: lo que se ve a cada lado y hacia arriba, por bloque de distancia (pantalla 16:9).
			double distance = Math.max(halfWidth / 1.15, halfHeight / 0.65) + body / 2.0;
			Vec3 focus = new Vec3(feet.x + between.x / 2.0, feet.y + (lowest + highest) / 2.0, feet.z + between.z / 2.0);
			return new Framing(focus, yaw, Mth.lerp(in.finale(), 10.0F, 5.0F), (float) distance, 0.0F);
		}
	};

	/** El Pokémon estorba a la cámara si está delante, a menos de estos bloques. */
	private static final double POKEMON_AHEAD_DISTANCE = 8.0;

	/**
	 * Datos de un fotograma.
	 *
	 * @param feet          pies del jugador
	 * @param scale         tamaño del jugador (1 = normal)
	 * @param startYaw      hacia dónde miraba al empezar
	 * @param ticks         tiempo desde que empezó la toma, con fracción
	 * @param finale        0 durante la carga, 1 en el encuadre final; en medio, la transición
	 * @param side          lado de la cámara: 1 = derecha del jugador, -1 = izquierda (el que esté más despejado)
	 * @param pokemon       pies del Pokémon, o {@code null} si no se encontró
	 * @param pokemonHeight alto del Pokémon
	 * @param pokemonWidth  ancho del Pokémon
	 * @param inFront       si hay que ver al jugador lo más de frente que se pueda
	 */
	record Input(Vec3 feet, float scale, float startYaw, float ticks, float finale, int side, Vec3 pokemon,
				 double pokemonHeight, double pokemonWidth, boolean inFront) {

		/** Más ancho que esto, el Pokémon taparía una cámara puesta casi de frente. En bloques. */
		private static final double MAX_WIDTH = 2.5;

		boolean closeToFront() {
			return inFront && pokemonWidth < MAX_WIDTH;
		}

		/** Punto a esa altura sobre los pies del jugador, en bloques. */
		Vec3 above(float height) {
			return feet.add(0.0, height * scale, 0.0);
		}

		/** Yaw con el que la cámara mira al jugador desde ese ángulo: 0 = de frente, 90 = desde su derecha. */
		float from(float angle) {
			return startYaw + 180.0F + angle;
		}

		boolean pokemonAhead() {
			if (pokemon == null) {
				return false;
			}
			Vec3 to = pokemon.subtract(feet);
			double distance = Math.sqrt(to.horizontalDistanceSqr());
			return distance < POKEMON_AHEAD_DISTANCE
					&& to.dot(Vec3.directionFromRotation(0.0F, startYaw)) > 0.5 * distance;
		}
	}

	/**
	 * Dónde va la cámara.
	 *
	 * @param focus    punto al que mira
	 * @param yaw      hacia dónde mira, en grados
	 * @param pitch    inclinación hacia abajo, en grados
	 * @param distance distancia hacia atrás desde {@code focus}, antes de escalar y de chocar
	 * @param shoulder desplazamiento hacia la derecha de la cámara, en bloques
	 */
	public record Framing(Vec3 focus, float yaw, float pitch, float distance, float shoulder) {
	}

	abstract Framing frame(Input in);

	/** Medidas del cristal de tera de Mega Showdown a tamaño 1, en bloques: radio con los pilares inclinados y alto. */
	private static final double CRYSTAL_RADIUS = 2.8;
	private static final double CRYSTAL_HEIGHT = 8.0;

	/**
	 * Plano general de la tera, de lado: entran el jugador y el cristal entero, con la cámara siempre fuera de él. No se
	 * elige en los ajustes: la usa {@link CinematicCamera#followPokemon}.
	 *
	 * @param crystalScale tamaño del cristal (1 = el del modelo de Mega Showdown)
	 */
	static Framing crystal(Input in, double crystalScale) {
		Vec3 feet = in.feet();
		Vec3 pokemon = in.pokemon() != null ? in.pokemon()
				: feet.add(Vec3.directionFromRotation(0.0F, in.startYaw()).scale(4.0));
		Vec3 between = pokemon.subtract(feet);
		double separation = Math.sqrt(between.horizontalDistanceSqr());
		float line = separation < 0.5 ? in.startYaw() + 90.0F : yawOf(between.x, between.z);
		double radius = CRYSTAL_RADIUS * crystalScale;
		double height = CRYSTAL_HEIGHT * crystalScale;
		double halfWidth = (separation + radius + 1.0) / 2.0;
		double distance = Math.max(halfWidth / 1.15, height * 0.5 / 0.65) + radius * 0.6;
		// Del borde de detrás del jugador al borde lejano del cristal.
		Vec3 middle = separation < 0.5 ? feet
				: feet.add(between.x / separation * (halfWidth - 1.0), 0.0, between.z / separation * (halfWidth - 1.0));
		Vec3 focus = new Vec3(middle.x, feet.y + between.y / 2.0 + height * 0.4, middle.z);
		return new Framing(focus, line - 80.0F * in.side(), 4.0F, (float) distance, 0.0F);
	}

	/** Alto y ancho de lo que hay que encuadrar de un gigante, respecto a su caja: los modelos sobresalen bastante. */
	private static final double GIANT_TALLER = 1.6;
	private static final double GIANT_WIDER = 1.3;

	/**
	 * Plano general del Dinamax, de lado: entran el jugador y el Pokémon mientras crece, con la cámara siempre fuera de su
	 * cuerpo. Sigue su tamaño de cada momento, porque algunos Gigamax son mucho mayores que su forma normal. No se elige en
	 * los ajustes: la usa {@link CinematicCamera#followGiant}.
	 *
	 * @param leastHeight alto que tendrá como poco, para alejarse ya antes de que crezca
	 * @param leastWidth  ancho que tendrá como poco
	 */
	static Framing giant(Input in, double leastHeight, double leastWidth) {
		Vec3 feet = in.feet();
		Vec3 pokemon = in.pokemon() != null ? in.pokemon()
				: feet.add(Vec3.directionFromRotation(0.0F, in.startYaw()).scale(4.0));
		Vec3 between = pokemon.subtract(feet);
		double separation = Math.sqrt(between.horizontalDistanceSqr());
		float line = separation < 0.5 ? in.startYaw() + 90.0F : yawOf(between.x, between.z);
		double height = Math.max(leastHeight, in.pokemonHeight()) * GIANT_TALLER;
		double radius = Math.max(leastWidth, in.pokemonWidth()) * GIANT_WIDER;
		// Sobre la línea que va del jugador (0) al Pokémon: si es muy ancho, también sobresale por detrás del jugador.
		double from = Math.min(-1.0, separation - radius);
		double to = separation + radius;
		double distance = Math.max((to - from) / 2.0 / 1.15, height * 0.5 / 0.65) + radius * 0.6;
		Vec3 along = separation < 0.5 ? Vec3.ZERO : new Vec3(between.x / separation, 0.0, between.z / separation);
		Vec3 focus = feet.add(along.scale((from + to) / 2.0)).add(0.0, between.y / 2.0 + height * 0.4, 0.0);
		return new Framing(focus, line - 80.0F * in.side(), 4.0F, (float) distance, 0.0F);
	}

	/** @return el nombre de la toma en la config y en las claves de traducción */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Vaivén suave de 1 a -1 y vuelta: tarda {@code halfPeriod} ticks en cruzar y empieza parado. */
	private static float swing(float ticks, float halfPeriod) {
		return (float) Math.cos(Math.PI * ticks / halfPeriod);
	}

	/** Yaw de Minecraft que mira en la dirección (dx, dz): delante = (-sen yaw, cos yaw). */
	private static float yawOf(double dx, double dz) {
		return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
	}
}
