package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.MegaEvolutionEvent;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.github.callmeiang.megaanim.selector.JokeDice;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Punto único al que llegan las Mega Evoluciones de jugadores.
 *
 * <ul>
 *   <li>Cuando el turno se cierra con una mega elegida (todos los actores confirmaron: en PvP, los dos jugadores):
 *       lo llama {@code BattleActorMixin}. Si es la <b>única</b> mega del turno, la animación empieza aquí, sin
 *       esperar a que la batalla lo resuelva.</li>
 *   <li>En batalla, cuando la mega ocurre: evento público {@code CobblemonEvents.MEGA_EVOLUTION}. Si la animación
 *       ya empezó al cerrarse el turno, solo se registra; si no, empieza aquí.</li>
 *   <li><b>Cola, con varias megas en el mismo turno:</b> ninguna empieza al cerrarse el turno; cada una espera a su
 *       evento. Cobblemon los emite de uno en uno, en el orden que decide la batalla, y Mega Showdown la pausa durante
 *       cada transformación: el segundo evento llega cuando el primero ya terminó.</li>
 *   <li>Fuera de batalla: lo llama {@code MegaGimmickMixin}; solo se registra en el log (decisión del usuario).</li>
 * </ul>
 *
 * <p>La animación la elige {@link AnimationSelector} según el activador equipado. Si tiene momento clave, se queda
 * en esa pose hasta que el Pokémon cambia de forma de verdad ({@link MegaTransformWatcher}).</p>
 */
public final class MegaEvolutionDetector {

	/** Cuánto vale una mega confirmada sin que llegue el evento: luego se olvida. */
	private static final long CONFIRM_EXPIRY_TICKS = MegaTransformWatcher.CONFIRM_TIMEOUT_TICKS;

	/**
	 * Pokémon (por UUID) cuya animación ya empezó al cerrarse el turno, con el tick de juego en que se cerró.
	 * El evento de mega los consume para no relanzar la animación.
	 */
	private static final Map<UUID, Long> STARTED_AT_CONFIRM = new HashMap<>();

	/** Una mega elegida en un turno recién cerrado. {@code player} es null si es de un NPC: solo cuenta para la cola. */
	private record ConfirmedMega(PokemonBattle battle, ServerPlayer player, Pokemon pokemon, Set<String> aspectsBefore) {
	}

	/**
	 * Megas de los turnos cerrados en este tick. Cobblemon recorre los actores uno a uno, así que con la primera aún no
	 * se sabe si habrá más: se juntan y se miran al final del tick ({@link #startLoneMegas}).
	 */
	private static final List<ConfirmedMega> CONFIRMED = new ArrayList<>();

	private MegaEvolutionDetector() {
	}

	/** Suscribe el camino de batalla. */
	public static void register() {
		// HIGHEST: se ejecuta ANTES que Mega Showdown (que usa NORMAL), para guardar la forma previa del Pokémon
		// y poder ver después cuándo cambia de verdad (MegaTransformWatcher).
		CobblemonEvents.MEGA_EVOLUTION.subscribe(Priority.HIGHEST, MegaEvolutionDetector::onBattleMega);
		MegaTransformWatcher.register();
		ServerTickEvents.END_SERVER_TICK.register(server -> startLoneMegas());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STARTED_AT_CONFIRM.clear();
			CONFIRMED.clear();
		});
	}

	/**
	 * Se cerró el turno y este actor había elegido la mega ({@code BattleActorMixin}): todos los actores ya
	 * confirmaron. Se anota; al final del tick se decide si empieza ya o espera su turno.
	 *
	 * @param server servidor de la batalla
	 * @param player entrenador, o null si la mega es de un NPC
	 */
	public static void onMegaConfirmed(MinecraftServer server, ServerPlayer player, BattlePokemon battlePokemon) {
		Pokemon pokemon = battlePokemon.getEffectedPokemon();
		ConfirmedMega mega = new ConfirmedMega(battlePokemon.getActor().getBattle(), player, pokemon,
				Set.copyOf(pokemon.getAspects()));
		if (server.isSameThread()) {
			CONFIRMED.add(mega);
		} else {
			server.execute(() -> CONFIRMED.add(mega));
		}
	}

	/** Empieza ya las megas que son la única de su batalla en el turno. Las demás esperan a su evento, en orden. */
	private static void startLoneMegas() {
		if (CONFIRMED.isEmpty()) {
			return;
		}
		List<ConfirmedMega> megas = List.copyOf(CONFIRMED);
		CONFIRMED.clear();
		for (ConfirmedMega mega : megas) {
			ServerPlayer player = mega.player();
			if (player == null || player.hasDisconnected()) {
				continue;
			}
			long inBattle = megas.stream().filter(other -> other.battle() == mega.battle()).count();
			if (inBattle > 1) {
				MegaAnimMod.LOGGER.info("{} megas en el mismo turno: la de {} espera a que le toque", inBattle,
						player.getGameProfile().getName());
				continue;
			}
			ActivatorAnimation chosen = select(player, mega.pokemon(), "Mega confirmada", true);
			STARTED_AT_CONFIRM.put(mega.pokemon().getUuid(), gameTime(player));
			startAnimation(player, mega.pokemon(), mega.battle(), chosen, mega.aspectsBefore(),
					MegaTransformWatcher.CONFIRM_TIMEOUT_TICKS);
		}
	}

	private static void onBattleMega(MegaEvolutionEvent event) {
		BattlePokemon battlePokemon = event.getPokemon();
		// Solo actores jugador: los NPC y los Pokémon salvajes son otros tipos de actor.
		if (battlePokemon.getActor() instanceof PlayerBattleActor actor) {
			ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
			if (player != null) {
				Pokemon pokemon = battlePokemon.getEffectedPokemon();
				PokemonBattle battle = actor.getBattle();
				// Copia ahora, antes de que MSD toque el Pokémon y aunque luego se cambie de hilo.
				Set<String> aspectsBefore = Set.copyOf(pokemon.getAspects());
				runOnServerThread(player, () -> onBattleMegaApplied(player, pokemon, battle, aspectsBefore));
			}
		}
	}

	private static void onBattleMegaApplied(ServerPlayer player, Pokemon pokemon, PokemonBattle battle,
											Set<String> aspectsBefore) {
		startLoneMegas(); // por si el evento llega en el mismo tick en que se cerró el turno
		ActivatorAnimation chosen = select(player, pokemon, "Mega", true);
		Long confirmedAt = STARTED_AT_CONFIRM.remove(pokemon.getUuid());
		if (confirmedAt != null && gameTime(player) - confirmedAt <= CONFIRM_EXPIRY_TICKS) {
			// La animación ya está en marcha desde que se cerró el turno: ahora que la mega ocurre, el cambio de forma
			// está cerca; el límite de espera pasa a ser el de la secuencia de MSD.
			MegaTransformWatcher.megaApplied(player);
			return;
		}
		startAnimation(player, pokemon, battle, chosen, aspectsBefore, MegaTransformWatcher.defaultTimeoutTicks());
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
	 * @param entry         entrada del activador; si tiene varias animaciones, aquí se tiran los dados
	 * @param battle        batalla de la mega; si termina antes del cambio de forma, se suelta la pose
	 * @param aspectsBefore aspectos del Pokémon antes de la mega; con ellos se detecta cuándo cambia de forma
	 * @param timeoutTicks  espera máxima del cambio de forma antes de soltar la pose igualmente
	 */
	private static void startAnimation(ServerPlayer player, Pokemon pokemon, PokemonBattle battle,
									   ActivatorAnimation entry, Set<String> aspectsBefore, int timeoutTicks) {
		// Aquí y no al elegir la entrada: una misma mega la elige dos veces (al confirmar y al ocurrir).
		ActivatorAnimation chosen = JokeDice.roll(player, entry);
		int keyTick = chosen.transformAtTick().orElse(PlayAnimationPayload.NO_TICK);
		int loopFromTick = chosen.holdLoopFromTick().orElse(PlayAnimationPayload.NO_TICK);
		boolean hold = keyTick >= 0;
		// Solo orienta a la cámara: la pausa real la marca el cambio de forma.
		int expectedHold = hold ? Math.max(0, MsdMegaTiming.applyAfterTicks() - keyTick) : 0;
		MegaAnimNetworking.broadcast(player, AnimationGroup.of(entry), chosen.animation(), chosen.durationTicks(), keyTick, loopFromTick, hold,
				expectedHold, chosen.activatorPosition());
		if (hold) {
			MegaTransformWatcher.watch(player, pokemon, battle, aspectsBefore, timeoutTicks);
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