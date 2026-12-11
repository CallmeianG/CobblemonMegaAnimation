package io.github.callmeiang.megaanim.client.camera;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * Tomas de la cámara cinemática. Cada una dice, en cada fotograma, a qué punto mira la cámara, desde qué ángulo y a
 * qué distancia ({@link Framing}); {@code CameraMixin} la coloca y la acerca si choca con un bloque, como la vista F5.
 *
 * <p>Los ángulos son los de Minecraft: yaw 0 mira hacia +Z (sur) y 90 hacia -X (oeste); pitch positivo mira hacia
 * abajo. {@code startYaw} es hacia dónde miraba el jugador al empezar:
 * se fija al principio para que la toma no tiemble si el jugador gira.</p>
 *
 * <p>El nombre de cada constante, en minúsculas, es su valor en {@code config/megaanim-client.json5} y la última parte
 * de sus claves de traducción: no se debe cambiar.</p>
 */
public enum CameraShot {

	/** De frente, girando despacio 120° alrededor del jugador (la toma original). */
	ORBIT {
		@Override
		Framing frame(Input in) {
			float yaw = in.startYaw() + 180.0F - 60.0F + 120.0F * in.eased();
			return new Framing(in.eye(), yaw, 12.0F, 4.0F, 0.0F);
		}
	},

	/** Desde arriba, casi en picado, con un giro corto: se ve el dibujo de las espirales y el emblema. */
	TOP {
		@Override
		Framing frame(Input in) {
			float yaw = in.startYaw() + 180.0F - 20.0F + 40.0F * in.eased();
			float distance = Mth.lerp(in.eased(), 6.5F, 5.5F);
			return new Framing(in.feet().add(0.0, 1.0, 0.0), yaw, 68.0F, distance, 0.0F);
		}
	},

	/** De lado y de frente a la vez (diagonal delante-derecha), inclinada, acercándose un poco. */
	SIDE {
		@Override
		Framing frame(Input in) {
			// startYaw - 135: la cámara queda delante a la derecha del jugador, mirándolo.
			float yaw = in.startYaw() - 150.0F + 30.0F * in.eased();
			float distance = Mth.lerp(in.eased(), 4.0F, 3.3F);
			return new Framing(in.feet().add(0.0, 1.3, 0.0), yaw, 22.0F, distance, 0.0F);
		}
	},

	/** Por detrás del jugador, sobre su hombro derecho, mirando hacia su Pokémon (o hacia delante si no lo encuentra). */
	BEHIND {
		@Override
		Framing frame(Input in) {
			float yaw = in.startYaw();
			if (in.pokemon() != null) {
				Vec3 toPokemon = in.pokemon().subtract(in.eye());
				if (toPokemon.horizontalDistanceSqr() > 0.25) {
					yaw = yawOf(toPokemon.x, toPokemon.z);
				}
			}
			float distance = Mth.lerp(in.eased(), 3.8F, 3.0F);
			return new Framing(in.eye(), yaw, 10.0F, distance, 0.7F);
		}
	},

	/**
	 * Plano general de lado: entran el jugador y su Pokémon a la vez, para ver la animación y la transformación de
	 * Mega Showdown juntas. Si no encuentra al Pokémon, supone que está unos bloques delante del jugador.
	 */
	OVERVIEW {
		@Override
		Framing frame(Input in) {
			Vec3 player = in.feet().add(0.0, 1.0, 0.0);
			Vec3 forward = Vec3.directionFromRotation(0.0F, in.startYaw());
			Vec3 pokemon = in.pokemon() != null ? in.pokemon() : player.add(forward.scale(4.0));
			double pokemonSize = in.pokemon() != null ? in.pokemonHeight() : 1.0;

			Vec3 between = pokemon.subtract(player);
			double separation = Math.sqrt(between.horizontalDistanceSqr());
			float yaw;
			if (separation < 0.5) {
				yaw = in.startYaw() + 180.0F; // encima uno del otro: de frente
			} else {
				// Mirar en perpendicular a la línea jugador-Pokémon, desde el lado de la derecha del jugador.
				Vec3 right = Vec3.directionFromRotation(0.0F, in.startYaw() + 90.0F);
				Vec3 look = new Vec3(between.z, 0.0, -between.x);
				// La cámara queda detrás de su mirada: para que esté a la derecha, tiene que mirar hacia la izquierda.
				if (look.dot(right) > 0.0) {
					look = look.scale(-1.0);
				}
				yaw = yawOf(look.x, look.z);
			}
			yaw += -8.0F + 16.0F * in.eased();
			float distance = (float) Math.max(5.0, separation * 0.8 + 3.0 + pokemonSize);
			Vec3 focus = player.add(pokemon).scale(0.5);
			return new Framing(focus, yaw, 18.0F, distance, 0.0F);
		}
	};

	/** Datos de un fotograma. {@code pokemon} es el centro del Pokémon, o {@code null} si no se encontró. */
	record Input(Vec3 eye, Vec3 feet, float startYaw, float eased, Vec3 pokemon, double pokemonHeight) {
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

	/** @return si la toma necesita saber dónde está el Pokémon */
	boolean followsPokemon() {
		return this == BEHIND || this == OVERVIEW;
	}

	/** @return el nombre de la toma en la config y en las claves de traducción */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Yaw de Minecraft que mira en la dirección (dx, dz): delante = (-sen yaw, cos yaw). */
	private static float yawOf(double dx, double dz) {
		return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
	}
}
