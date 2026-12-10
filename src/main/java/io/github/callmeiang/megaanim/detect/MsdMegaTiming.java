package io.github.callmeiang.megaanim.detect;

import com.github.yajatkaul.mega_showdown.api.codec.Effect;
import com.github.yajatkaul.mega_showdown.api.codec.particles.SnowStormParticle;
import io.github.callmeiang.megaanim.MegaAnimMod;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/**
 * Tiempos de la secuencia de Mega Evolución en batalla de Mega Showdown, leídos de su efecto
 * {@code mega_showdown:mega_evolution} (datos de MSD en {@code data/mega_showdown/mega_showdown/effect/}).
 *
 * <p><b>Frágil:</b> es la única clase que usa la API de efectos de MSD ({@link Effect},
 * {@link SnowStormParticle}), verificada en MSD 1.4+1.8.4+1.21.1. En esa versión, {@code megaEvolveInBattle}
 * aplica el efecto así:</p>
 * <ul>
 *   <li>pausa la batalla {@code battle_pause_apply} segundos;</li>
 *   <li>cambia la forma del Pokémon pasados {@code snowstorm.apply_after} segundos.</li>
 * </ul>
 * <p>Si MSD cambia o quita esa API, aquí se avisa una vez en el log y se devuelve 0: la animación empieza en el
 * acto, como antes de la sincronía, y nada se cae. Los valores se leen en cada mega, sin guardarlos, para seguir
 * un {@code /reload} o un pack de datos que cambie esos tiempos.</p>
 */
public final class MsdMegaTiming {

	private static final String MEGA_EFFECT_ID = "mega_showdown:mega_evolution";

	private static final AtomicBoolean WARNED = new AtomicBoolean();

	private MsdMegaTiming() {
	}

	/** @return ticks desde la mega hasta que MSD cambia la forma del Pokémon; 0 si no se puede saber */
	public static int applyAfterTicks() {
		return read(effect -> effect.snowStorm().flatMap(SnowStormParticle::apply_after));
	}

	/** @return ticks que MSD pausa la batalla tras la mega; 0 si no se puede saber */
	public static int battlePauseTicks() {
		return read(Effect::battle_pause_apply);
	}

	private static int read(Function<Effect, Optional<Float>> field) {
		try {
			Effect effect = Effect.getEffect(MEGA_EFFECT_ID);
			if (effect == null) {
				warnOnce("MSD no tiene el efecto " + MEGA_EFFECT_ID, null);
				return 0;
			}
			return field.apply(effect).map(seconds -> Math.max(0, Math.round(seconds * 20.0F))).orElse(0);
		} catch (LinkageError | RuntimeException e) {
			// LinkageError: MSD cambió o quitó la clase o el método (NoSuchMethodError, NoClassDefFoundError...).
			warnOnce("No se pudieron leer los tiempos de mega de MSD; la animación empezará sin retraso", e);
			return 0;
		}
	}

	private static void warnOnce(String message, Throwable cause) {
		if (WARNED.compareAndSet(false, true)) {
			MegaAnimMod.LOGGER.warn(message, cause);
		}
	}
}
