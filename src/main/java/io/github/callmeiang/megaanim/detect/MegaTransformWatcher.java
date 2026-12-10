package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Vigila, tick a tick, a los Pokémon que acaban de megaevolucionar en batalla hasta que su forma cambia de verdad,
 * y entonces suelta la pausa de la animación de su entrenador ({@link MegaAnimNetworking#releaseHold}).
 *
 * <p>Por qué se observa en vez de calcularse: Mega Showdown aplica la forma con su propio retraso, y en la
 * práctica no coincide con el {@code apply_after} de su efecto. "La forma cambió" = los aspectos del Pokémon
 * ({@code Pokemon.getAspects()}) ya no son los que tenía antes de la mega. Si no cambian antes del límite,
 * se suelta igual, para que nadie se quede congelado.</p>
 *
 * <p>Todo se usa desde el hilo del servidor.</p>
 */
public final class MegaTransformWatcher {

	/** Límite si MSD no da su pausa de batalla: 15 s. */
	private static final int FALLBACK_TIMEOUT_TICKS = 300;

	/**
	 * Límite desde que el jugador elige la mega hasta que la batalla la aplica (60 s): incluye esperar a que el
	 * rival elija. Cuando la mega ocurre, el límite pasa a ser {@link #defaultTimeoutTicks()} ({@link #megaApplied}).
	 */
	public static final int CHOICE_TIMEOUT_TICKS = 1200;

	private static final class Watch {
		private final ServerPlayer player;
		private final Pokemon pokemon;
		private final Set<String> aspectsBefore;
		private int timeoutTicks;
		private int elapsedTicks;

		private Watch(ServerPlayer player, Pokemon pokemon, Set<String> aspectsBefore, int timeoutTicks) {
			this.player = player;
			this.pokemon = pokemon;
			this.aspectsBefore = aspectsBefore;
			this.timeoutTicks = timeoutTicks;
		}
	}

	/** Un vigilante por jugador: una mega nueva sustituye a la anterior. */
	private static final Map<UUID, Watch> WATCHES = new HashMap<>();

	private MegaTransformWatcher() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(MegaTransformWatcher::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WATCHES.clear());
	}

	/** @return límite de espera desde que la mega ocurre: la pausa de batalla de MSD, o 15 s si no se conoce */
	public static int defaultTimeoutTicks() {
		int pause = MsdMegaTiming.battlePauseTicks();
		return pause > 0 ? pause : FALLBACK_TIMEOUT_TICKS;
	}

	/**
	 * Empieza a vigilar al Pokémon.
	 *
	 * @param aspectsBefore aspectos del Pokémon antes de que Mega Showdown aplicara la mega
	 * @param timeoutTicks  pasado este tiempo sin cambio de forma, se suelta la animación igualmente
	 */
	public static void watch(ServerPlayer player, Pokemon pokemon, Set<String> aspectsBefore, int timeoutTicks) {
		WATCHES.put(player.getUUID(), new Watch(player, pokemon, aspectsBefore, timeoutTicks));
	}

	/** La mega elegida acaba de ocurrir en la batalla: el límite de espera vuelve a contar, ya con el de MSD. */
	public static void megaApplied(ServerPlayer player) {
		Watch watch = WATCHES.get(player.getUUID());
		if (watch != null) {
			watch.elapsedTicks = 0;
			watch.timeoutTicks = defaultTimeoutTicks();
		}
	}

	private static void tick(MinecraftServer server) {
		for (Iterator<Watch> it = WATCHES.values().iterator(); it.hasNext(); ) {
			Watch watch = it.next();
			if (watch.player.hasDisconnected()) {
				it.remove(); // nadie a quien avisar
				continue;
			}
			watch.elapsedTicks++;
			if (!watch.pokemon.getAspects().equals(watch.aspectsBefore)) {
				MegaAnimMod.LOGGER.info("Cambio de forma de {} detectado {} ticks después de la mega (o de elegirla)",
						watch.pokemon.getSpecies().getName(), watch.elapsedTicks);
				it.remove();
				MegaAnimNetworking.releaseHold(watch.player);
			} else if (watch.elapsedTicks >= watch.timeoutTicks) {
				MegaAnimMod.LOGGER.warn("{} no cambió de forma en {} ticks; se suelta la animación igualmente",
						watch.pokemon.getSpecies().getName(), watch.timeoutTicks);
				it.remove();
				MegaAnimNetworking.releaseHold(watch.player);
			}
		}
	}
}
