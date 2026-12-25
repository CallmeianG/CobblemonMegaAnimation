package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Guion de la Teraesfera (o de la flecha de cristal del Omniaro) en cada animación: en qué tick pasa cada cosa y quién la lleva (una mano, las dos o nadie,
 * mientras va por el aire). De aquí sale su posición exacta; la dibujan y la decoran los efectos de la tera.
 *
 * @param grab    la mano coge la esfera del cinturón
 * @param charge  empieza a cargarse
 * @param flash   la carga termina en un destello
 * @param release sale hacia el Pokémon
 * @param hit     llega al Pokémon; debe coincidir con {@code transform_at_tick} de sus datos
 * @param strike  si sale de un golpe (puñetazo o remate) en vez de un lanzamiento: va recta y con onda de choque
 * @param arrow   en vez de la esfera, una flecha de cristal que se forma en la mano: el Omniaro no lleva esfera
 * @param style   dibujo de la carga
 * @param legs    tramos entre {@code grab} y {@code release}, en orden
 */
public record TeraOrbPath(int grab, int charge, int flash, int release, int hit, boolean strike, boolean arrow, Charge style,
						  List<Leg> legs) {

	/** Dibujo de las estrellas mientras se carga. */
	public enum Charge {
		/** Brazos en espiral de cara a la cámara. */
		GALAXY,
		/** Aros inclinados que se cierran sobre la esfera. */
		ORBIT,
		/** Energía que sube en hélice desde el suelo. */
		RISE,
		/** Arco de luz en la muñeca del Omniaro, con la cuerda en la otra mano. */
		BOW,
		/** Broma del 67: en vez de la esfera, un 6 y un 7 que botan sobre las manos y se juntan. */
		SIX_SEVEN
	}

	/** Quién lleva la esfera en un tramo. */
	public enum Hold { RIGHT, LEFT, BOTH, AIR, ARROW }

	/**
	 * Un tramo.
	 *
	 * @param from   tick en que empieza; acaba donde empieza el siguiente
	 * @param height en el aire, cuánto sube sobre la línea recta, en bloques
	 * @param hover  en el aire, si se queda flotando arriba en vez de subir y caer
	 */
	public record Leg(int from, Hold hold, double height, boolean hover) {

		private static Leg held(int from, Hold hold) {
			return new Leg(from, hold, 0.0, false);
		}
	}

	private TeraOrbPath(int grab, int charge, int flash, int release, int hit, boolean strike, Charge style, List<Leg> legs) {
		this(grab, charge, flash, release, hit, strike, false, style, legs);
	}

	private static final TeraOrbPath SKY = new TeraOrbPath(7, 16, 40, 48, 56, false, Charge.GALAXY,
			List.of(Leg.held(7, Hold.RIGHT)));
	private static final TeraOrbPath HANDS = new TeraOrbPath(6, 14, 40, 50, 58, false, Charge.GALAXY,
			List.of(Leg.held(6, Hold.LEFT), Leg.held(12, Hold.BOTH), Leg.held(43, Hold.RIGHT)));
	private static final TeraOrbPath PALM = new TeraOrbPath(7, 16, 40, 49, 57, false, Charge.ORBIT,
			List.of(Leg.held(7, Hold.RIGHT)));
	private static final TeraOrbPath PUNCH = new TeraOrbPath(6, 12, 30, 44, 49, true, Charge.ORBIT,
			List.of(Leg.held(6, Hold.LEFT), new Leg(36, Hold.AIR, 0.4, false)));
	private static final TeraOrbPath SPIKE = new TeraOrbPath(7, 18, 40, 50, 55, true, Charge.RISE,
			List.of(Leg.held(7, Hold.RIGHT), new Leg(14, Hold.AIR, 0.2, true)));

	private static final TeraOrbPath BOW = new TeraOrbPath(28, 28, 47, 53, 58, true, true, Charge.BOW,
			List.of(Leg.held(28, Hold.ARROW)));

	private static final TeraOrbPath SIX_SEVEN = new TeraOrbPath(6, 10, 40, 48, 56, true, Charge.SIX_SEVEN,
			List.of(Leg.held(6, Hold.BOTH)));

	/** @return si se lanza la Teraesfera; si no, se queda en el cinturón */
	public boolean throwsOrb() {
		return !arrow && style != Charge.SIX_SEVEN;
	}

	/** @return el guion de esa animación, o {@code null} si no usa la esfera (se queda en el cinturón) */
	public static TeraOrbPath of(ResourceLocation animation) {
		if (!animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return null;
		}
		return switch (animation.getPath()) {
			case "tera_orb" -> SKY;
			case "tera_orb_hands" -> HANDS;
			case "tera_orb_palm" -> PALM;
			case "tera_orb_punch" -> PUNCH;
			case "tera_orb_spike" -> SPIKE;
			case "omni_ring_tera" -> BOW;
			case "six_seven_tera" -> SIX_SEVEN;
			default -> null;
		};
	}

	/**
	 * Dónde está la esfera entre {@link #grab} y {@link #release}.
	 *
	 * @return derecha, arriba y delante, en bloques desde los pies del jugador, o {@code null} si no se puede saber
	 */
	public Vec3 position(ResourceLocation animation, float time) {
		int index = 0;
		while (index + 1 < legs.size() && time >= legs.get(index + 1).from()) {
			index++;
		}
		Leg leg = legs.get(index);
		if (leg.hold() != Hold.AIR) {
			return held(animation, leg.hold(), time);
		}
		// Sale de donde la soltó el tramo anterior y acaba en quien la recibe: el siguiente, o la mano que la golpea.
		boolean last = index + 1 == legs.size();
		int until = last ? release : legs.get(index + 1).from();
		Vec3 start = held(animation, legs.get(index - 1).hold(), leg.from());
		Vec3 end = held(animation, last ? Hold.RIGHT : legs.get(index + 1).hold(), until);
		if (start == null || end == null) {
			return null;
		}
		float along = Mth.clamp((time - leg.from()) / (until - leg.from()), 0.0F, 1.0F);
		if (!leg.hover()) {
			return start.lerp(end, along).add(0.0, 4.0 * along * (1.0 - along) * leg.height(), 0.0);
		}
		// Sube rápido, frena y se queda flotando con un vaivén hasta que la alcanzan.
		float rise = Mth.clamp((time - leg.from()) / 9.0F, 0.0F, 1.0F);
		double eased = 1.0 - Math.pow(1.0 - rise, 3.0);
		double settle = Mth.clamp((until - time) / 4.0F, 0.0F, 1.0F);
		double bob = Math.sin((time - leg.from()) * 0.35) * 0.05;
		return start.lerp(end, eased).add(0.0, (leg.height() + bob) * eased * settle, 0.0);
	}

	private static Vec3 held(ResourceLocation animation, Hold hold, float time) {
		if (hold == Hold.ARROW) {
			return AnimationPlayer.anchorPositionAt(animation, time, ActivatorAnchor.ARROW);
		}
		Vec3 right = hold == Hold.LEFT ? null : AnimationPlayer.anchorPositionAt(animation, time, ActivatorAnchor.ORB_RIGHT_HAND);
		Vec3 left = hold == Hold.RIGHT ? null : AnimationPlayer.anchorPositionAt(animation, time, ActivatorAnchor.ORB_LEFT_HAND);
		if (hold == Hold.BOTH) {
			return right == null || left == null ? null : right.lerp(left, 0.5);
		}
		return hold == Hold.LEFT ? left : right;
	}
}
