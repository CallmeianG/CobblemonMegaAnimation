package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.TerastallizationEvent;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.dispatch.DispatchResult;
import com.cobblemon.mod.common.battles.dispatch.DispatchResultKt;
import com.cobblemon.mod.common.battles.dispatch.WaitDispatch;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.network.TeraEffectsPayload;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import io.github.callmeiang.megaanim.selector.JokeDice;
import io.github.callmeiang.megaanim.selector.Mechanic;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Teracristalización en batalla: lanza la animación del jugador.
 *
 * <ul>
 *   <li>{@link #beforeTera}: lo llama {@code TerastallizeInstructionMixin} justo antes de que Cobblemon ponga la tera en
 *       la cola de la batalla. Pone delante la animación y una espera de {@code transform_at_tick} ticks, así que el
 *       cristal de Mega Showdown empieza cuando la esfera ya se lanzó. Con varias teras en un turno, cada una lleva su
 *       animación y su espera, en orden.</li>
 *   <li>Evento {@code TERASTALLIZATION}: si la animación no empezó antes, empieza aquí, a la vez que el cristal.</li>
 * </ul>
 *
 * <p>Los efectos los pone cada cliente ({@code TeraEffects}) con el teratipo y el Pokémon que se le envían. Mega
 * Showdown pone el cristal y la corona.</p>
 */
public final class TeraDetector {

	private static final float TICKS_PER_SECOND = 20.0F;

	/** Pokémon (por UUID) cuya animación ya empezó antes de la tera; el evento los consume para no repetirla. */
	private static final Set<UUID> STARTED = new HashSet<>();

	private TeraDetector() {
	}

	public static void register() {
		CobblemonEvents.TERASTALLIZATION.subscribe(Priority.HIGHEST, TeraDetector::onTera);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STARTED.clear());
	}

	/** Pone la animación y su espera en la cola de la batalla. Hay que llamarlo antes de que se encole la tera. */
	public static void beforeTera(PokemonBattle battle, BattlePokemon battlePokemon) {
		if (battlePokemon.getActor() instanceof PlayerBattleActor actor) {
			battle.dispatch(b -> startAndWait(actor, battlePokemon.getEffectedPokemon()));
		}
	}

	/** Le toca a esta tera (en el tick de la batalla): empieza la animación y la cola espera hasta el lanzamiento. */
	private static DispatchResult startAndWait(PlayerBattleActor actor, Pokemon pokemon) {
		try {
			ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
			if (player != null && !player.hasDisconnected()) {
				STARTED.add(pokemon.getUuid());
				int waitTicks = start(player, pokemon);
				if (waitTicks > 0) {
					return new WaitDispatch(waitTicks / TICKS_PER_SECOND);
				}
			}
		} catch (RuntimeException e) {
			// Un error aquí cerraría la batalla: mejor una tera sin animación.
			MegaAnimMod.LOGGER.warn("No se pudo empezar la animación de la tera.", e);
		}
		return DispatchResultKt.getGO();
	}

	private static void onTera(TerastallizationEvent event) {
		// Solo actores jugador: los NPC y los Pokémon salvajes son otros tipos de actor.
		if (!(event.getPokemon().getActor() instanceof PlayerBattleActor actor)) {
			return;
		}
		ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
		if (player == null) {
			return;
		}
		Pokemon pokemon = event.getPokemon().getEffectedPokemon();
		runOnServerThread(player, () -> {
			if (!STARTED.remove(pokemon.getUuid())) {
				start(player, pokemon);
			}
		});
	}

	/** @return ticks desde ahora hasta que el Pokémon debe empezar a cambiar; 0 si no hay animación */
	private static int start(ServerPlayer player, Pokemon pokemon) {
		ItemStack activator = ActivatorLookup.findTeraActivator(player);
		Optional<ActivatorAnimation> entry = AnimationSelector.select(activator, Mechanic.TERA);
		MegaAnimMod.LOGGER.info("Tera: jugador={} pokemon={} teratipo={} activador={} animacion={}",
				player.getGameProfile().getName(), pokemon.getSpecies().getName(), pokemon.getTeraType().showdownId(),
				activator.isEmpty() ? "ninguno" : BuiltInRegistries.ITEM.getKey(activator.getItem()),
				entry.map(e -> e.animation().toString()).orElse("ninguna"));
		if (entry.isEmpty()) {
			return 0;
		}
		ActivatorAnimation chosen = JokeDice.roll(player, entry.get());
		MegaAnimNetworking.broadcast(player, AnimationGroup.of(entry.get()), chosen.animation(), chosen.durationTicks(), PlayAnimationPayload.NO_TICK,
				PlayAnimationPayload.NO_TICK, false, 0, chosen.activatorPosition());
		PokemonEntity entity = pokemon.getEntity();
		MegaAnimNetworking.broadcastTeraEffects(player, pokemon.getTeraType().showdownId(),
				entity == null ? TeraEffectsPayload.NO_POKEMON : entity.getId());
		return chosen.transformAtTick().orElse(0);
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
}
