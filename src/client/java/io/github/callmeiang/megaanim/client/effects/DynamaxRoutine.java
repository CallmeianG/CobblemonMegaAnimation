package io.github.callmeiang.megaanim.client.effects;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ActivatorAnchor;
import io.github.callmeiang.megaanim.client.AnimationPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Guion de la Poké Ball en cada animación del Dinamax: en qué tick pasa cada cosa, dónde está la bola y cómo sale hacia el
 * Pokémon. Para una animación nueva basta con añadir aquí su guion.
 *
 * @param grab    aparece en la mano
 * @param recall  empieza el haz que retira al Pokémon; {@code recalled} es cuando ya está dentro
 * @param charge  la Maximuñequera empieza a cargarla
 * @param flash   destello: la bola se vuelve gigante
 * @param release sale hacia el Pokémon
 * @param hit     llega; debe coincidir con {@code transform_at_tick} de sus datos
 * @param flight  forma del último vuelo
 * @param twirl   giro sobre sí misma antes de salir, o {@code null}
 * @param gates   ticks en que se abren los anillos de luz por los que saldrá disparada (Omniaro); vacío en las demás
 * @param digits  tick en que la bola se convierte en el 6 y el 7 de la broma, o {@link #NO_DIGITS}
 * @param holds   quién la tiene entre {@code grab} y {@code release}; en los huecos va por el aire de uno a otro
 */
public record DynamaxRoutine(ResourceLocation animation, int grab, int recall, int recalled, int charge, int flash, int release, int hit,
					  Flight flight, Twirl twirl, List<Integer> gates, int digits, List<Hold> holds) {

	private static final int NO_DIGITS = -1;

	private DynamaxRoutine(ResourceLocation animation, int grab, int recall, int recalled, int charge, int flash, int release, int hit,
						   Flight flight, Twirl twirl, List<Integer> gates, List<Hold> holds) {
		this(animation, grab, recall, recalled, charge, flash, release, hit, flight, twirl, gates, NO_DIGITS, holds);
	}

	enum Grip {
		/** Mano derecha, la de la Maximuñequera. */
		RIGHT,
		BOTH,
		/** Quieta en un punto del suelo. */
		GROUND,
		/** Flotando delante de la mano derecha: la sostiene la energía del Omniaro. */
		FLOAT,
		/** Apoyada en el pie derecho, en la dirección de la pierna. */
		FOOT
	}

	/**
	 * @param arc cuánto sube en el salto desde el tramo anterior, en bloques
	 * @param gap en el suelo, a qué distancia delante del jugador; flotando, cuánto se separa de la mano. En bloques
	 */
	record Hold(int from, int until, Grip grip, double arc, double gap) {
	}

	/**
	 * @param arc    altura sobre la recta, en bloques
	 * @param curve  cuánto se abre hacia la derecha del jugador antes de volver, en bloques; negativo, a la izquierda (la cámara del mod suele ir a la derecha)
	 * @param struck si sale de un golpe: con onda de choque
	 */
	record Flight(double arc, double curve, boolean struck) {
	}

	record Twirl(int from, int until, float degreesPerTick) {
	}

	/** Diámetro de la bola en la mano y ya gigante, en bloques. */
	static final float SMALL = 0.26F;
	static final float GIANT = 1.15F;

	private static final float GROW_TICKS = 7.0F;
	/** Lo que tarda la segunda mano en coger la bola que ya tenía la derecha. */
	private static final float SECOND_HAND_TICKS = 8.0F;

	/** Lo que tarda en separarse de la mano para flotar. */
	private static final float FLOAT_TICKS = 8.0F;

	private static final Map<ResourceLocation, DynamaxRoutine> ALL = Stream.of(
			// Por encima de la cabeza, de espaldas.
			new DynamaxRoutine(id("dynamax_band"), 5, 10, 18, 31, 52, 84, 98, new Flight(2.6, 0.0, false), null, List.of(), List.of(
					held(5, 52, Grip.RIGHT), held(52, 84, Grip.BOTH))),
			// Chilena: se la lanza hacia arriba y la remata de espaldas en el aire.
			new DynamaxRoutine(id("dynamax_band_bicycle_kick"), 5, 10, 18, 30, 46, 84, 98, new Flight(0.9, 0.0, true), null, List.of(), List.of(
					held(5, 46, Grip.RIGHT), held(46, 62, Grip.BOTH), new Hold(84, 84, Grip.FOOT, 1.2, 0.0))),
			// Tiro libre: la deja en el suelo, coge carrera y la golpea con efecto.
			new DynamaxRoutine(id("dynamax_band_free_kick"), 5, 10, 18, 30, 46, 86, 100, new Flight(1.7, -2.2, true), null, List.of(), List.of(
					held(5, 21, Grip.RIGHT), new Hold(27, 86, Grip.GROUND, 0.2, 1.3))),
			// Lanzamiento de martillo: gira sobre sí mismo con la bola en las manos.
			new DynamaxRoutine(id("dynamax_band_hammer"), 5, 10, 18, 28, 44, 84, 98, new Flight(2.2, 0.0, false), null, List.of(), List.of(
					held(5, 44, Grip.RIGHT), held(44, 84, Grip.BOTH))),
			// Mate de baloncesto: la hace girar en la mano, un bote, salto y mate.
			new DynamaxRoutine(id("dynamax_band_dunk"), 5, 10, 18, 28, 44, 86, 98, new Flight(0.5, 0.0, true), new Twirl(24, 52, 26.0F), List.of(), List.of(
					held(5, 52, Grip.RIGHT), new Hold(58, 59, Grip.GROUND, 0.1, 1.2), new Hold(65, 86, Grip.BOTH, 0.0, 0.0))),
			// Omniaro: el aro es un cañón. La bola flota ante la palma y sale disparada por los anillos.
			new DynamaxRoutine(id("omni_ring_dynamax"), 28, 34, 42, 46, 62, 88, 101, new Flight(0.35, 0.0, true), null, List.of(74, 78, 82), List.of(
					held(28, 46, Grip.RIGHT), new Hold(46, 88, Grip.FLOAT, 0.0, 0.28))),
			// Broma del 67: la bola se convierte en los números, que crecen con cada bote hasta ser gigantes.
			new DynamaxRoutine(id("six_seven_dynamax"), 5, 10, 18, 22, 66, 78, 90, new Flight(1.2, 0.0, true), null, List.of(), 28, List.of(
					held(5, 20, Grip.RIGHT), held(24, 78, Grip.BOTH)))
	).collect(Collectors.toUnmodifiableMap(DynamaxRoutine::animation, Function.identity()));

	/** @return el guion de esa animación, o {@code null} si no es del Dinamax */
	public static DynamaxRoutine of(ResourceLocation animation) {
		return animation == null ? null : ALL.get(animation);
	}

	private static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, path);
	}

	private static Hold held(int from, int until, Grip grip) {
		return new Hold(from, until, grip, 0.0, 0.0);
	}

	/** Tick en que la cámara empieza a alejarse: al lanzarla o, si hay anillos, cuando se va a abrir el último. */
	int cameraLeavesAt() {
		return gates.isEmpty() ? release : gates.getLast() - 3;
	}

	/** Si es la broma del 67. */
	boolean joke() {
		return digits != NO_DIGITS;
	}

	/** Diámetro de la bola, en bloques. */
	float size(float time) {
		float grown = Mth.clamp((time - flash) / GROW_TICKS, 0.0F, 1.0F);
		// Se pasa un poco y vuelve: parece que late al hincharse.
		float eased = grown >= 1.0F ? 1.0F : 1.0F - (1.0F - grown) * (1.0F - grown) * Mth.cos(grown * 5.0F);
		return Mth.lerp(eased, SMALL, GIANT);
	}

	/** Cuánto ha girado sobre sí misma antes de salir, en grados. */
	float twirled(float time) {
		return twirl == null ? 0.0F : (Mth.clamp(time, twirl.from, twirl.until) - twirl.from) * twirl.degreesPerTick;
	}

	/** @return si en ese tick la bola gigante toca el suelo tras venir por el aire */
	boolean bouncesAt(int tick) {
		return holds.stream().anyMatch(hold -> hold.grip == Grip.GROUND && hold.from == tick && tick > flash);
	}

	/**
	 * Centro de la bola entre {@link #grab} y {@link #release}.
	 *
	 * @return derecha, arriba y delante, en bloques desde los pies del jugador, o {@code null} si no se puede saber
	 */
	Vec3 position(float time) {
		int index = 0;
		while (index + 1 < holds.size() && time >= holds.get(index + 1).from) {
			index++;
		}
		Hold hold = holds.get(index);
		if (time <= hold.until || index + 1 == holds.size()) {
			return at(index, time);
		}
		Hold next = holds.get(index + 1);
		Vec3 start = at(index, hold.until);
		Vec3 end = at(index + 1, next.from);
		if (start == null || end == null) {
			return null;
		}
		double along = (time - hold.until) / (next.from - hold.until);
		return start.lerp(end, along).add(0.0, 4.0 * along * (1.0 - along) * next.arc, 0.0);
	}

	private Vec3 at(int index, float time) {
		Hold hold = holds.get(index);
		float size = size(time);
		return switch (hold.grip) {
			case GROUND -> new Vec3(0.0, size * 0.5, hold.gap);
			case FOOT -> beyond(joint(ActivatorAnchor.RIGHT_HIP, time), joint(ActivatorAnchor.RIGHT_FOOT, time), size * 0.5);
			case RIGHT -> inHands(joint(ActivatorAnchor.ORB_RIGHT_HAND, time), size, time);
			case FLOAT -> {
				float out = Mth.clamp((time - hold.from) / FLOAT_TICKS, 0.0F, 1.0F);
				double bob = Math.sin(time * 0.35) * 0.03;
				yield beyond(joint(ActivatorAnchor.SHOULDERS, time), joint(ActivatorAnchor.ORB_RIGHT_HAND, time),
						(size - SMALL) * 0.5 + (hold.gap + bob) * out);
			}
			case BOTH -> {
				Vec3 right = joint(ActivatorAnchor.ORB_RIGHT_HAND, time);
				Vec3 left = joint(ActivatorAnchor.ORB_LEFT_HAND, time);
				boolean alreadyHeld = index > 0 && holds.get(index - 1).until == hold.from;
				float both = alreadyHeld ? Mth.clamp((time - hold.from) / SECOND_HAND_TICKS, 0.0F, 1.0F) : 1.0F;
				yield right == null || left == null ? null : inHands(right.lerp(left, both * 0.5), size, time);
			}
		};
	}

	/** Se aleja de los hombros lo que mide de más, para no meterse en el cuerpo. */
	private Vec3 inHands(Vec3 hands, float size, float time) {
		return beyond(joint(ActivatorAnchor.SHOULDERS, time), hands, (size - SMALL) * 0.5);
	}

	private Vec3 joint(ActivatorAnchor anchor, float time) {
		return AnimationPlayer.anchorPositionAt(animation, time, anchor);
	}

	private static Vec3 beyond(Vec3 from, Vec3 to, double distance) {
		return from == null || to == null ? null : to.add(to.subtract(from).normalize().scale(distance));
	}
}
