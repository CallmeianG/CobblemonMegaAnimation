package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.ZMoveUsedEvent;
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
import io.github.callmeiang.megaanim.network.ZMoveEffectsPayload;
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
 * Movimientos Z en batalla: lanza la animación del jugador. Funciona como {@link TeraDetector}.
 *
 * <ul>
 *   <li>{@link #beforeZMove}: lo llama {@code ZPowerInstructionMixin} justo antes de que Cobblemon ponga el poder Z en la
 *       cola de la batalla. Pone delante la animación y una espera de {@code transform_at_tick} ticks: el aura de Mega
 *       Showdown y el movimiento llegan cuando la energía ya le ha dado al Pokémon.</li>
 *   <li>Evento {@code ZPOWER_USED}: si la animación no empezó antes, empieza aquí, a la vez que el aura.</li>
 * </ul>
 */
public final class ZMoveDetector {

	private static final float TICKS_PER_SECOND = 20.0F;

	/** Pokémon (por UUID) cuya animación ya empezó antes del poder Z; el evento los consume para no repetirla. */
	private static final Set<UUID> STARTED = new HashSet<>();

	private ZMoveDetector() {
	}

	public static void register() {
		CobblemonEvents.ZPOWER_USED.subscribe(Priority.HIGHEST, ZMoveDetector::onZMove);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STARTED.clear());
	}

	/** Pone la animación y su espera en la cola de la batalla. Hay que llamarlo antes de que se encole el poder Z. */
	public static void beforeZMove(PokemonBattle battle, BattlePokemon battlePokemon) {
		if (battlePokemon.getActor() instanceof PlayerBattleActor actor) {
			battle.dispatch(b -> startAndWait(actor, battlePokemon.getEffectedPokemon()));
		}
	}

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
			// Un error aquí cerraría la batalla: mejor un movimiento Z sin animación.
			MegaAnimMod.LOGGER.warn("No se pudo empezar la animación del movimiento Z.", e);
		}
		return DispatchResultKt.getGO();
	}

	private static void onZMove(ZMoveUsedEvent event) {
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

	/** @return ticks desde ahora hasta que el Pokémon debe recibir el poder Z; 0 si no hay animación */
	private static int start(ServerPlayer player, Pokemon pokemon) {
		ItemStack activator = ActivatorLookup.findZActivator(player);
		Optional<ActivatorAnimation> entry = AnimationSelector.select(activator, Mechanic.Z_MOVE);
		String type = ZCrystalTypes.of(pokemon);
		MegaAnimMod.LOGGER.info("Movimiento Z: jugador={} pokemon={} tipo={} activador={} animacion={}",
				player.getGameProfile().getName(), pokemon.getSpecies().getName(), type,
				activator.isEmpty() ? "ninguno" : BuiltInRegistries.ITEM.getKey(activator.getItem()),
				entry.map(e -> e.forCrystal(ZCrystalTypes.crystal(pokemon), type).animation().toString()).orElse("ninguna"));
		if (entry.isEmpty()) {
			return 0;
		}
		// Cada tipo tiene su baile, y algunos cristales de un solo Pokémon, el suyo.
		ActivatorAnimation dance = entry.get().forCrystal(ZCrystalTypes.crystal(pokemon), type);
		ActivatorAnimation chosen = JokeDice.roll(player, dance);
		MegaAnimNetworking.broadcast(player, AnimationGroup.of(entry.get()), chosen.animation(), chosen.durationTicks(),
				PlayAnimationPayload.NO_TICK, PlayAnimationPayload.NO_TICK, false, 0, chosen.activatorPosition());
		PokemonEntity entity = pokemon.getEntity();
		MegaAnimNetworking.broadcastZMoveEffects(player, type,
				entity == null ? ZMoveEffectsPayload.NO_POKEMON : entity.getId());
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
