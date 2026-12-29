package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.dispatch.DispatchResult;
import com.cobblemon.mod.common.battles.dispatch.DispatchResultKt;
import com.cobblemon.mod.common.battles.dispatch.WaitDispatch;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.network.DynamaxEffectsPayload;
import io.github.callmeiang.megaanim.network.MegaAnimNetworking;
import io.github.callmeiang.megaanim.network.PlayAnimationPayload;
import io.github.callmeiang.megaanim.selector.ActivatorAnimation;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import io.github.callmeiang.megaanim.selector.AnimationSelector;
import io.github.callmeiang.megaanim.selector.JokeDice;
import io.github.callmeiang.megaanim.selector.Mechanic;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Dinamax y Gigamax en batalla: lanza la animación del jugador y hace que el Pokémon espere a la Poké Ball.
 *
 * <p>Lo llama {@code DynamaxEventsMixin} cuando Mega Showdown iba a hacerlo crecer. Se ponen en la cola de la batalla la
 * animación, una espera de {@code transform_at_tick} ticks y, al final, lo que iba a hacer Mega Showdown. Si el jugador
 * no tiene animación para su activador, no se retrasa nada.</p>
 */
public final class DynamaxDetector {

	private static final float TICKS_PER_SECOND = 20.0F;

	/** Pokémon (por UUID) que esperan en la cola para crecer. */
	private static final Set<UUID> WAITING = new HashSet<>();
	/** Se está ejecutando lo que se retrasó: hay que dejarlo pasar. Todo ocurre en el hilo del servidor. */
	private static boolean resuming;

	private DynamaxDetector() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WAITING.clear());
	}

	/**
	 * @param grow lo que hace Mega Showdown al empezar el Dinamax
	 * @return si se retrasa: quien llama no debe hacer nada más
	 */
	public static boolean delayStart(PokemonBattle battle, BattlePokemon battlePokemon, Runnable grow) {
		if (resuming || !(battlePokemon.getActor() instanceof PlayerBattleActor actor)) {
			return false;
		}
		ServerPlayer player = actor.getEntity(); // null si el jugador se desconectó
		if (player == null) {
			return false;
		}
		ItemStack activator = ActivatorLookup.findDynamaxActivator(player);
		Optional<ActivatorAnimation> entry = AnimationSelector.select(activator, Mechanic.DYNAMAX);
		Pokemon pokemon = battlePokemon.getEffectedPokemon();
		MegaAnimMod.LOGGER.info("Dinamax: jugador={} pokemon={} activador={} animacion={}",
				player.getGameProfile().getName(), pokemon.getSpecies().getName(),
				activator.isEmpty() ? "ninguno" : BuiltInRegistries.ITEM.getKey(activator.getItem()),
				entry.map(e -> e.animation().toString()).orElse("ninguna"));
		if (entry.isEmpty()) {
			return false;
		}
		WAITING.add(pokemon.getUuid());
		battle.dispatch(b -> startAndWait(actor, pokemon, entry.get()));
		battle.dispatch(b -> {
			WAITING.remove(pokemon.getUuid());
			return resume(grow);
		});
		return true;
	}

	/** Si el Dinamax acaba cuando aún espera para crecer, acabará después de crecer. @return si se retrasa */
	public static boolean delayEnd(PokemonBattle battle, BattlePokemon battlePokemon, Runnable shrink) {
		if (resuming || !WAITING.contains(battlePokemon.getEffectedPokemon().getUuid())) {
			return false;
		}
		battle.dispatch(b -> resume(shrink));
		return true;
	}

	private static DispatchResult resume(Runnable original) {
		resuming = true;
		try {
			original.run();
		} finally {
			resuming = false;
		}
		return DispatchResultKt.getGO();
	}

	private static DispatchResult startAndWait(PlayerBattleActor actor, Pokemon pokemon, ActivatorAnimation entry) {
		try {
			ServerPlayer player = actor.getEntity();
			if (player != null && !player.hasDisconnected()) {
				int waitTicks = start(player, pokemon, entry);
				if (waitTicks > 0) {
					return new WaitDispatch(waitTicks / TICKS_PER_SECOND);
				}
			}
		} catch (RuntimeException e) {
			// Un error aquí cerraría la batalla: mejor un Dinamax sin animación.
			MegaAnimMod.LOGGER.warn("No se pudo empezar la animación del Dinamax.", e);
		}
		return DispatchResultKt.getGO();
	}

	/** @return ticks desde ahora hasta que el Pokémon debe empezar a crecer */
	private static int start(ServerPlayer player, Pokemon pokemon, ActivatorAnimation entry) {
		ActivatorAnimation chosen = JokeDice.roll(player, entry);
		MegaAnimNetworking.broadcast(player, AnimationGroup.of(entry), chosen.animation(), chosen.durationTicks(),
				PlayAnimationPayload.NO_TICK, PlayAnimationPayload.NO_TICK, false, 0, chosen.activatorPosition());
		PokemonEntity entity = pokemon.getEntity();
		MegaAnimNetworking.broadcastDynamaxEffects(player, BuiltInRegistries.ITEM.getKey(pokemon.getCaughtBall().item()),
				entity == null ? DynamaxEffectsPayload.NO_POKEMON : entity.getId());
		return chosen.transformAtTick().orElse(0);
	}
}
