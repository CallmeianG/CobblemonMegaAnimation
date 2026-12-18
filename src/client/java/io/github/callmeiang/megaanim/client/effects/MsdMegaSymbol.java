package io.github.callmeiang.megaanim.client.effects;

import com.cobblemon.mod.common.api.snowstorm.BedrockParticleOptions;
import com.cobblemon.mod.common.client.particle.BedrockParticleOptionsRepository;
import com.cobblemon.mod.common.client.particle.ParticleStorm;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Símbolo de Mega Evolución de Mega Showdown sobre el jugador, al final de la mega.
 *
 * <p><b>Frágil:</b> es la única clase que usa el motor de partículas Snowstorm (formato Bedrock) de Cobblemon
 * ({@link BedrockParticleOptionsRepository}, {@link ParticleStorm}), verificado con {@code javap} en Cobblemon 1.8.4.
 * Solo se <b>llama</b> al efecto {@value #SYMBOL_EFFECT} por su id: el archivo y su textura son de Mega Showdown y
 * vienen en su jar; este mod no los copia ni los incluye.</p>
 *
 * <p>Ese efecto pone el símbolo {@value #EFFECT_OFFSET_Y} bloques por encima de donde se lanza (su
 * {@code emitter_shape_point}), así que se lanza esa distancia por debajo del punto pedido.</p>
 *
 * <p>Si el efecto no existe (MSD lo renombró o quitó) o la API de Cobblemon cambió, se avisa una vez en el log y
 * {@link #spawn} devuelve {@code false}: quien llama usa entonces el emblema propio ({@link EmblemEffect}).</p>
 */
final class MsdMegaSymbol {

	private static final String SYMBOL_EFFECT = "cobblemon:mega_evolution_icon";
	private static final ResourceLocation SYMBOL_ID = ResourceLocation.parse(SYMBOL_EFFECT);
	/** Altura a la que el efecto dibuja el símbolo sobre su punto de lanzamiento, sin entidad (MSD 1.4). */
	private static final double EFFECT_OFFSET_Y = 2.6;

	private static final AtomicBoolean WARNED = new AtomicBoolean();

	private MsdMegaSymbol() {
	}

	/**
	 * Lanza el símbolo centrado en {@code center}.
	 *
	 * @return si se lanzó; si no, hay que usar el emblema propio
	 */
	static boolean spawn(ClientLevel level, Vec3 center) {
		try {
			BedrockParticleOptions effect = BedrockParticleOptionsRepository.INSTANCE.getEffect(SYMBOL_ID);
			if (effect == null) {
				warnOnce("Mega Showdown no tiene el efecto " + SYMBOL_EFFECT + "; se usa el emblema propio", null);
				return false;
			}
			ParticleStorm storm = ParticleStorm.Companion.createAtPosition(level, effect,
					center.subtract(0.0, EFFECT_OFFSET_Y, 0.0));
			storm.spawn();
			return true;
		} catch (LinkageError | RuntimeException e) {
			// LinkageError: Cobblemon cambió o quitó la clase o el método (NoSuchMethodError, NoClassDefFoundError...).
			warnOnce("No se pudo lanzar el símbolo de Mega Showdown; se usa el emblema propio", e);
			return false;
		}
	}

	private static void warnOnce(String message, Throwable cause) {
		if (WARNED.compareAndSet(false, true)) {
			MegaAnimMod.LOGGER.warn(message, cause);
		}
	}
}
