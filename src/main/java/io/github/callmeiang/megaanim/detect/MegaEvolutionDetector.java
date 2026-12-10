package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.MegaEvolutionEvent;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Punto único al que llegan las Mega Evoluciones de jugadores.
 *
 * <ul>
 *   <li>En batalla: se suscribe al evento público {@code CobblemonEvents.MEGA_EVOLUTION}.</li>
 *   <li>Fuera de batalla: lo llama {@code MegaGimmickMixin}.</li>
 * </ul>
 *
 * <p>La animación la elige {@link AnimationSelector} según el activador equipado y solo se lanza si la mega
 * ocurre en batalla; fuera de ella la mega se registra en el log con la animación que se habría elegido.</p>
 */
public final class MegaEvolutionDetector {

	private MegaEvolutionDetector() {
	}

	/** Suscribe el camino de batalla. */
	public static void register() {
		// LOWEST: se ejecuta después de que Mega Showdown haya aplicado la forma.
		CobblemonEvents.MEGA_EVOLUTION.subscribe(Priority.LOWEST, MegaEvolutionDetector::onBattleMega);
	}

	private static void onBattleMega(MegaEvolutionEvent event) {
		BattlePokemon battlePokemon = event.getPokemon();
		// Solo actores jugador: los NPC y los Pokémon salvajes son otros tipos de actor.
		if (battlePokemon.getActor() instanceof PlayerBattleActor actor) {
			ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
			if (player != null) {
				onMegaEvolved(player, battlePokemon.getEffectedPokemon(), true);
			}
		}
	}

	/** Registra la mega en el log y, si fue en batalla, avisa a los clientes para que reproduzcan la animación. */
	public static void onMegaEvolved(ServerPlayer player, Pokemon pokemon, boolean inBattle) {
		MinecraftServer server = player.getServer();
		if (server != null && !server.isSameThread()) {
			server.execute(() -> onMegaEvolved(player, pokemon, inBattle));
			return;
		}
		// Si el aviso vino de otro hilo, el jugador pudo salir mientras se reenviaba.
		if (player.hasDisconnected()) {
			return;
		}

		MegaEvolutionContext context = new MegaEvolutionContext(
				player, pokemon, ActivatorLookup.findMegaActivator(player), inBattle);
		ActivatorAnimation chosen = AnimationSelector.select(context.activator());
		MegaAnimMod.LOGGER.info("Mega: jugador={} pokemon={} activador={} animacion={} ({}) batalla={}",
				context.player().getGameProfile().getName(),
				context.pokemon().getSpecies().getName(),
				describe(context.activator()),
				chosen.animation(), chosen.id(),
				context.inBattle() ? "si" : "no");

		// La animación solo se lanza en batalla. Fuera de ella la mega se detecta y se registra en el log,
		// pero no se anima (decisión del usuario).
		if (context.inBattle()) {
			MegaAnimNetworking.broadcast(context.player(), chosen.animation(), chosen.durationTicks());
		}
	}

	private static String describe(ItemStack activator) {
		return activator.isEmpty() ? "ninguno" : BuiltInRegistries.ITEM.getKey(activator.getItem()).toString();
	}
}
