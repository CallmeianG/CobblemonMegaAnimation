package io.github.callmeiang.megaanim.client;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.resources.ResourceLocation;

/**
 * Movimiento que se suma a la pose mientras la animación espera a que el Pokémon se transforme. Cada accesorio tiene
 * el suyo; las animaciones que no estén en {@link #of} (también las de otros packs) usan {@link #BOUNCE}.
 *
 * <p>Aquí solo hay números: grados, píxeles y ticks. Los aplica {@link AnimationPlayer}. Todos los movimientos empiezan
 * en cero, para que no haya un salto al llegar a la pausa.</p>
 */
enum HoldMotion {

	/** Broma del 67: la propia animación repite el gesto; no hay nada que sumar. */
	NONE {
		@Override
		void move(Pose pose, float ticks) {
		}
	},

	/**
	 * Pulseras y tobillera: rebote rítmico, como la guardia de los juegos de pelea clásicos. Las rodillas se flexionan
	 * lo justo para que los pies no se hundan en el suelo, el peso pasa de un pie a otro y los brazos llegan un poco más
	 * tarde que el cuerpo.
	 */
	BOUNCE {
		@Override
		void move(Pose pose, float ticks) {
			float down = swell(ticks, 16.0F);
			float late = swell(Math.max(0.0F, ticks - 2.0F), 16.0F);
			float side = wave(ticks, 32.0F, 0.0F);
			// Nunca estira del todo las rodillas: si no, darían un tirón en lo alto de cada rebote.
			crouch(pose, 0.3F + 0.9F * down);
			pose.body[Z] = 1.5F * side;
			pose.torso[X] = 3.5F * down;
			pose.torso[Y] = 4.0F * side;
			pose.head[X] = 2.0F * late;
			pose.head[Z] = -1.5F * side; // la mirada se queda nivelada
			// Los brazos suben un poco cuando el cuerpo baja (X negativo = hacia arriba/delante).
			pose.rightArm[X] = -6.0F * late + 2.0F * side;
			pose.leftArm[X] = -6.0F * late - 2.0F * side;
		}
	},

	/** Gafas de Maxie: casi quieto, calculador. Respira, se gira despacio y cada poco se recoloca las gafas. */
	ADJUST_GLASSES {
		@Override
		void move(Pose pose, float ticks) {
			float push = pulse(ticks, 56.0F, 22.0F, 14.0F);
			pose.rightArm[X] = -12.0F * push;
			pose.head[X] = -14.0F * push;
			pose.torso[X] = -2.0F * swell(ticks, 56.0F);
			pose.body[Y] = 5.0F * wave(ticks, 112.0F, 0.0F);
		}
	},

	/** Anillo de Lysandre: el puño acumula energía y tiembla; el cuerpo aguanta el empuje, en oleadas. */
	CHARGED_FIST {
		@Override
		void move(Pose pose, float ticks) {
			float charge = swell(ticks, 44.0F);
			pose.leftArm[X] = -4.0F * charge + 1.3F * charge * (float) Math.sin(ticks * 2.3F);
			pose.leftArm[Y] = 1.0F * charge * (float) Math.sin(ticks * 2.9F);
			pose.rightArm[Z] = 10.0F * charge;
			pose.torso[X] = -4.0F * charge;
			pose.head[X] = 6.0F * charge;
		}
	},

	/** Collar de Archie: se mece con los brazos abiertos, como en la cubierta de un barco. */
	SEA_SWAY {
		@Override
		void move(Pose pose, float ticks) {
			pose.body[Z] = 5.0F * wave(ticks, 52.0F, 0.0F);
			// Los brazos y la cabeza llegan un poco más tarde que el cuerpo.
			float late = wave(ticks, 52.0F, 7.0F);
			pose.rightArm[Z] = 9.0F * late;
			pose.leftArm[Z] = 9.0F * late;
			pose.head[Z] = 5.0F * late;
		}
	},

	/** Collar de Diantha: respiración lenta, con una mano en el amuleto y la otra en alto, que se mece despacio. */
	CALM_BREATH {
		@Override
		void move(Pose pose, float ticks) {
			float breath = swell(ticks, 60.0F);
			float drift = wave(ticks, 120.0F, 0.0F);
			pose.torso[X] = -3.0F * breath;
			pose.leftArm[X] = -4.0F * breath; // la mano sube con el pecho
			pose.rightArm[X] = 5.0F * breath;
			pose.rightArm[Z] = 6.0F * drift;
			pose.head[X] = -4.0F * breath;
			pose.head[Z] = 4.0F * drift;
			pose.body[Z] = 1.5F * drift;
		}
	},

	/** Tiara de Lisia: contoneo de escenario, girando la cintura a un lado y a otro con la cabeza ladeada. */
	STAGE_SWAY {
		@Override
		void move(Pose pose, float ticks) {
			float side = wave(ticks, 32.0F, 0.0F);
			pose.body[Y] = 12.0F * side;
			pose.body[Z] = 3.0F * side;
			pose.head[Z] = -7.0F * side;
		}
	},

	/**
	 * Guante de Korrina: una kata que se repite. Respira en la zancada, suelta un puñetazo con la derecha mientras
	 * recoge el guante, y vuelve a golpear con el guante hundiéndose en la postura.
	 */
	MARTIAL_FOCUS {
		@Override
		void move(Pose pose, float ticks) {
			float at = ticks % 46.0F;
			// 0 = guante al frente; 1 = puño derecho al frente y guante recogido.
			float punch = snap(at, 14.0F, 4.0F) - snap(at, 25.0F, 4.0F);
			// Cada golpe hunde la postura de golpe y la recupera despacio.
			float impact = hit(at, 15.0F, 10.0F) + hit(at, 26.0F, 18.0F);
			float breath = swell(Math.min(at, 14.0F), 14.0F);

			pose.rightArm[X] = -126.0F * punch + 8.0F * breath;
			pose.rightArm[Z] = -10.0F * punch;
			pose.rightElbow = 100.0F * punch;
			pose.leftArm[X] = 112.0F * punch - 6.0F * impact - 5.0F * breath;
			pose.leftArm[Z] = -14.0F * punch;
			pose.body[Y] = 14.0F * punch;
			pose.torso[X] = 5.0F * impact - 3.0F * breath;
			pose.torso[Y] = 8.0F * punch;
			pose.head[Y] = -14.0F * punch; // la mirada no se aparta del rival
			pose.head[X] = 4.0F * breath - 4.0F * impact;

			// Zancada más honda sin mover los pies: la rodilla de delante avanza y la pierna de atrás se estira.
			float deep = impact + 0.3F * breath;
			pose.bodyDropPixels = 0.85F * deep;
			pose.leftLeg[X] = -10.0F * deep;
			pose.leftKnee = 10.0F * deep;
			pose.rightLeg[X] = 8.0F * deep;
		}
	},

	/** Pulsera de May: saludo al público. El brazo en alto ondea y la cabeza lo acompaña. */
	SHOW_WAVE {
		@Override
		void move(Pose pose, float ticks) {
			float wave = wave(ticks, 20.0F, 0.0F);
			float side = wave(ticks, 40.0F, 0.0F);
			pose.leftArm[Z] = 9.0F * wave;
			pose.head[Z] = 4.0F * side;
			pose.body[Y] = 5.0F * side;
			pose.rightArm[X] = 3.0F * side;
		}
	},

	/** Brazalete de Brendan: rodilla en tierra, recupera el aliento sin separar el puño del suelo. */
	GROUNDED_BREATH {
		@Override
		void move(Pose pose, float ticks) {
			float breath = swell(ticks, 36.0F);
			pose.head[X] = -7.0F * breath;
			pose.rightArm[Z] = 9.0F * breath;
			pose.rightArm[X] = 5.0F * breath;
		}
	},

	/** Mega Aro: aguanta la pose en tensión, con los dos brazos estirándose a la vez hacia el cielo. */
	HERO_TENSION {
		@Override
		void move(Pose pose, float ticks) {
			float pull = swell(ticks, 40.0F);
			pose.leftArm[Z] = -7.0F * pull;
			pose.rightArm[X] = -7.0F * pull;
			pose.torso[X] = -3.0F * pull;
			pose.head[X] = -5.0F * pull;
			pose.body[Z] = 1.5F * wave(ticks, 80.0F, 0.0F);
		}
	},

	/**
	 * Omniaro, apuntando al rival: el brazo del aro tiembla con la energía en pulsos y la otra mano lo sujeta con más
	 * fuerza. El brazo derecho lleva el aro, así que no se dobla.
	 */
	OMNI_AIM {
		@Override
		void move(Pose pose, float ticks) {
			float press = swell(ticks, 22.0F);
			float buzz = press * (float) Math.sin(ticks * 3.1F);
			pose.rightArm[X] = -3.0F * press + 0.9F * buzz;
			pose.rightArm[Y] = 0.6F * buzz;
			pose.leftArm[X] = -4.0F * press;
			pose.torso[X] = -2.0F * press;
			pose.head[X] = 2.0F * press;
			pose.body[Z] = 0.6F * buzz;
		}
	},

	/** Pulsera, brazos en cruz: acumula fuerza. Se encoge en oleadas y los brazos tiemblan, como si fueran a abrirse. */
	CROSS_CHARGE {
		@Override
		void move(Pose pose, float ticks) {
			float charge = swell(ticks, 30.0F);
			float shake = charge * (float) Math.sin(ticks * 2.4F);
			crouch(pose, 0.3F + 1.1F * charge);
			pose.leftArm[X] = 7.0F * charge + shake;
			pose.rightArm[X] = 7.0F * charge - shake;
			pose.leftArm[Y] = 5.0F * charge;
			pose.rightArm[Y] = -5.0F * charge;
			pose.torso[X] = 5.0F * charge;
			pose.head[X] = 6.0F * charge;
		}
	},

	/** Pulsera, estocada: en guardia de esgrima, avanza y retrocede con el brazo por delante. */
	FENCER {
		@Override
		void move(Pose pose, float ticks) {
			float push = swell(ticks, 26.0F);
			float late = swell(Math.max(0.0F, ticks - 3.0F), 26.0F);
			// Abre las piernas lo que baja el cuerpo: los pies no se despegan del suelo.
			pose.bodyDropPixels = 0.75F * push;
			pose.leftLeg[Z] = -7.0F * push;
			pose.rightLeg[Z] = 7.0F * push;
			pose.leftArm[X] = -7.0F * late;
			pose.rightArm[Z] = 12.0F * late;
			pose.torso[Z] = 2.0F * push;
			pose.head[X] = 4.0F * late;
		}
	},

	/** Pulsera, por encima del hombro: tranquilo y seguro. El puño en alto marca el ritmo y la cabeza asiente. */
	OVER_SHOULDER {
		@Override
		void move(Pose pose, float ticks) {
			float beat = swell(ticks, 24.0F);
			float sway = wave(ticks, 48.0F, 0.0F);
			pose.leftArm[X] = 7.0F * beat;
			pose.leftArm[Z] = 5.0F * sway;
			pose.body[Y] = 4.0F * sway;
			pose.head[X] = 5.0F * beat;
			pose.rightArm[Z] = 5.0F * beat;
			pose.torso[X] = -2.0F * beat;
		}
	};

	private static final int X = 0;
	private static final int Y = 1;
	private static final int Z = 2;

	/** Lo que se suma a cada parte: giros {@code [x, y, z]} en grados y cuánto baja el cuerpo en píxeles. */
	static final class Pose {
		/** Todo el jugador de una pieza. */
		final float[] body = new float[3];
		final float[] torso = new float[3];
		final float[] head = new float[3];
		final float[] rightArm = new float[3];
		final float[] leftArm = new float[3];
		float bodyDropPixels;
		final float[] rightLeg = new float[3];
		final float[] leftLeg = new float[3];
		/** Flexiones, en grados. El brazo izquierdo no tiene: los accesorios no siguen el codo. */
		float rightKnee;
		float leftKnee;
		float rightElbow;
	}

	/** Baja el cuerpo flexionando las rodillas, con los pies en su sitio: muslo y pantorrilla miden 6 píxeles cada uno. */
	private static void crouch(Pose pose, float pixels) {
		float angle = (float) Math.toDegrees(Math.acos(1.0 - pixels / 12.0));
		pose.bodyDropPixels = pixels;
		pose.rightLeg[X] = -angle;
		pose.leftLeg[X] = -angle;
		pose.rightKnee = 2.0F * angle;
		pose.leftKnee = 2.0F * angle;
	}

	/** @param ticks tiempo desde que empezó la espera, con fracción */
	abstract void move(Pose pose, float ticks);

	/** @return el movimiento de espera de esa animación */
	static HoldMotion of(ResourceLocation animation) {
		if (!animation.getNamespace().equals(MegaAnimMod.MOD_ID)) {
			return BOUNCE;
		}
		return switch (animation.getPath()) {
			case "maxie_glasses" -> ADJUST_GLASSES;
			case "lysandre_ring" -> CHARGED_FIST;
			case "archie_anchor" -> SEA_SWAY;
			case "diantha_mega_charm" -> CALM_BREATH;
			case "lisia_mega_tiara" -> STAGE_SWAY;
			case "bracelet_cross" -> CROSS_CHARGE;
			case "omni_ring_mega" -> OMNI_AIM;
			case "bracelet_lunge" -> FENCER;
			case "bracelet_turn" -> OVER_SHOULDER;
			case "korrina_glove" -> MARTIAL_FOCUS;
			case "may_bracelet" -> SHOW_WAVE;
			case "brendan_mega_cuff" -> GROUNDED_BREATH;
			case "mega_ring" -> HERO_TENSION;
			case "six_seven" -> NONE;
			default -> BOUNCE;
		};
	}

	/** De 0 a 1 y vuelta a 0 en cada periodo, suave. */
	private static float swell(float ticks, float period) {
		return (float) (1.0 - Math.cos(2.0 * Math.PI * ticks / period)) / 2.0F;
	}

	/** De -1 a 1, empezando en 0. Con retraso, se queda en 0 hasta que le toca. */
	private static float wave(float ticks, float period, float delay) {
		return (float) Math.sin(2.0 * Math.PI * Math.max(0.0F, ticks - delay) / period);
	}

	/** De 0 a 1 desde {@code start}, en {@code length} ticks: sale rápido y frena al llegar, como un golpe. */
	private static float snap(float ticks, float start, float length) {
		float left = 1.0F - Math.clamp((ticks - start) / length, 0.0F, 1.0F);
		return 1.0F - left * left * left;
	}

	/** Golpe en {@code start}: sube a 1 en 3 ticks y vuelve a 0 a los {@code length}. */
	private static float hit(float ticks, float start, float length) {
		float at = ticks - start;
		if (at <= 0.0F || at >= length) {
			return 0.0F;
		}
		return at < 3.0F ? at / 3.0F : (1.0F + (float) Math.cos(Math.PI * (at - 3.0F) / (length - 3.0F))) / 2.0F;
	}

	/** Un solo gesto de 0 a 1 y vuelta por periodo: empieza en {@code start} y dura {@code length} ticks. */
	private static float pulse(float ticks, float period, float start, float length) {
		float at = ticks % period - start;
		return at <= 0.0F || at >= length ? 0.0F : swell(at, length);
	}
}
