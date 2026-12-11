package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.MegaEvolutionEvent;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Punto único al que llegan las Mega Evoluciones de jugadores.
 *
 * <ul>
 *   <li>Al confirmar un ataque con el botón de mega: lo llama {@code BattleActorMixin}. La animación empieza aquí,
 *       sin esperar a que la batalla resuelva el turno.</li>
 *   <li>En batalla, cuando la mega ocurre: evento público {@code CobblemonEvents.MEGA_EVOLUTION}. Si la animación
 *       ya empezó al elegir, solo se registra; si no (p. ej. el mixin dejó de funcionar), empieza aquí.</li>
 *   <li>Fuera de batalla: lo llama {@code MegaGimmickMixin}; solo se registra en el log (decisión del usuario).</li>
 * </ul>
 *
 * <p>La animación la elige {@link AnimationSelector} según el activador equipado. Si tiene momento clave, se queda
 * en esa pose hasta que el Pokémon cambia de forma de verdad ({@link MegaTransformWatcher}).</p>
 */
public final class MegaEvolutionDetector {

	/** Cuánto vale una elección de mega sin que llegue el evento (60 s): luego se olvida. */
	private static final long CHOICE_EXPIRY_TICKS = 1200;

	/**
	 * Pokémon (por UUID) cuya animación ya empezó al elegir la mega, con el tick de juego en que se eligió.
	 * El evento de mega los consume para no relanzar la animación.
	 */
	private static final Map<UUID, Long> STARTED_AT_CHOICE = new HashMap<>();

	private MegaEvolutionDetector() {
	}

	/** Suscribe el camino de batalla. */
	public static void register() {
		// HIGHEST: se ejecuta ANTES que Mega Showdown (que usa NORMAL), para guardar la forma previa del Pokémon
		// y poder ver después cuándo cambia de verdad (MegaTransformWatcher).
		CobblemonEvents.MEGA_EVOLUTION.subscribe(Priority.HIGHEST, MegaEvolutionDetector::onBattleMega);
		MegaTransformWatcher.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STARTED_AT_CHOICE.clear());
	}

	/**
	 * El jugador confirmó un ataque con el botón de mega ({@code BattleActorMixin}). Empieza la animación ya; la
	 * mega llegará cuando la batalla resuelva el turno.
	 */
	public static void onMegaChosen(ServerPlayer player, BattlePokemon battlePokemon) {
		Pokemon pokemon = battlePokemon.getEffectedPokemon();
		Set<String> aspectsBefore = Set.copyOf(pokemon.getAspects());
		runOnServerThread(player, () -> {
			ActivatorAnimation chosen = select(player, pokemon, "Mega elegida", true);
			STARTED_AT_CHOICE.put(pokemon.getUuid(), gameTime(player));
			// Hasta que la batalla resuelva el turno puede pasar mucho (p. ej. esperar al rival): límite largo.
			startAnimation(player, pokemon, chosen, aspectsBefore, MegaTransformWatcher.CHOICE_TIMEOUT_TICKS);
		});
	}

	private static void onBattleMega(MegaEvolutionEvent event) {
		BattlePokemon battlePokemon = event.getPokemon();
		// Solo actores jugador: los NPC y los Pokémon salvajes son otros tipos de actor.
		if (battlePokemon.getActor() instanceof PlayerBattleActor actor) {
			ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
			if (player != null) {
				Pokemon pokemon = battlePokemon.getEffectedPokemon();
				// Copia ahora, antes de que MSD toque el Pokémon y aunque luego se cambie de hilo.
				Set<String> aspectsBefore = Set.copyOf(pokemon.getAspects());
				runOnServerThread(player, () -> onBattleMegaApplied(player, pokemon, aspectsBefore));
			}
		}
	}

	private static void onBattleMegaApplied(ServerPlayer player, Pokemon pokemon, Set<String> aspectsBefore) {
		ActivatorAnimation chosen = select(player, pokemon, "Mega", true);
		Long chosenAt = STARTED_AT_CHOICE.remove(pokemon.getUuid());
		if (chosenAt != null && gameTime(player) - chosenAt <= CHOICE_EXPIRY_TICKS) {
			// La animación ya está en marcha desde la elección: ahora que la mega ocurre, el cambio de forma está
			// cerca; el límite de espera pasa a ser el de la secuencia de MSD.
			MegaTransformWatcher.megaApplied(player);
			return;
		}
		startAnimation(player, pokemon, chosen, aspectsBefore, MegaTransformWatcher.defaultTimeoutTicks());
	}

	/** Mega fuera de batalla ({@code MegaGimmickMixin}): solo se registra en el log, sin animación. */
	public static void onMegaEvolved(ServerPlayer player, Pokemon pokemon, boolean inBattle) {
		runOnServerThread(player, () -> select(player, pokemon, "Mega", inBattle));
	}

	/** Elige la animación según el activador equipado y lo deja en el log. */
	private static ActivatorAnimation select(ServerPlayer player, Pokemon pokemon, String what, boolean inBattle) {
		MegaEvolutionContext context = new MegaEvolutionContext(
				player, pokemon, ActivatorLookup.findMegaActivator(player), inBattle);
		ActivatorAnimation chosen = AnimationSelector.select(context.activator());
		MegaAnimMod.LOGGER.info("{}: jugador={} pokemon={} activador={} animacion={} ({}) batalla={}",
				what,
				context.player().getGameProfile().getName(),
				context.pokemon().getSpecies().getName(),
				describe(context.activator()),
				chosen.animation(), chosen.id(),
				context.inBattle() ? "si" : "no");
		return chosen;
	}

	/**
	 * Lanza la animación ya. Si tiene momento clave, se queda en esa pose hasta que el Pokémon cambie de forma.
	 *
	 * @param aspectsBefore aspectos del Pokémon antes de la mega; con ellos se detecta cuándo cambia de forma
	 * @param timeoutTicks  espera máxima del cambio de forma antes de soltar la pose igualmente
	 */
	private static void startAnimation(ServerPlayer player, Pokemon pokemon, ActivatorAnimation chosen,
									   Set<String> aspectsBefore, int timeoutTicks) {
		int keyTick = chosen.transformAtTick().orElse(PlayAnimationPayload.NO_TICK);
		int loopFromTick = chosen.holdLoopFromTick().orElse(PlayAnimationPayload.NO_TICK);
		boolean hold = keyTick >= 0;
		// Solo orienta a la cámara: la pausa real la marca el cambio de forma.
		int expectedHold = hold ? Math.max(0, MsdMegaTiming.applyAfterTicks() - keyTick) : 0;
		MegaAnimNetworking.broadcast(player, chosen.animation(), chosen.durationTicks(), keyTick, loopFromTick, hold,
				expectedHold, chosen.activatorPosition());
		if (hold) {
			MegaTransformWatcher.watch(player, pokemon, aspectsBefore, timeoutTicks);
		}
	}

	/** Ejecuta en el hilo del servidor; si el jugador salió mientras tanto, no hace nada. */
	private static void runOnServerThread(ServerPlayer player, Runnable action) {
		MinecraftServer server = player.getServer();
		if (server != null && !server.isSameThread()) {
			server.execute(() -> runOnServerThread(player, action));
			return;
		}
		if (!player.hasDisconnected()) {
			action.run();
		}
	}

	private static long gameTime(ServerPlayer player) {
		return player.server.overworld().getGameTime();
	}

	private static String describe(ItemStack activator) {
		return activator.isEmpty() ? "ninguno" : BuiltInRegistries.ITEM.getKey(activator.getItem()).toString();
	}
}