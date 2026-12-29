package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.github.yajatkaul.mega_showdown.event.CobbleEvents;
import io.github.callmeiang.megaanim.detect.DynamaxDetector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * QUINTO MIXIN DEL PROYECTO. Frágil: depende de dos métodos privados de Mega Showdown.
 *
 * <p>Sirve para que el Pokémon crezca cuando la Poké Ball ya se lanzó. Mega Showdown lo hace crecer en cuanto se lee el
 * mensaje del Dinamax, sin pasar por la cola de la batalla, y su evento público no se puede cancelar ni retrasar.</p>
 *
 * <p>Aquí no se cambia lo que hacen: {@link DynamaxDetector} pone en la cola la animación, su espera y, después, la misma
 * llamada a Mega Showdown. {@code require = 0}: si Mega Showdown los cambia, el juego no se cae; crece como sin este
 * mod, sin animación. Ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = CobbleEvents.class, remap = false)
public abstract class DynamaxEventsMixin {

	@Shadow
	private static void dynamaxStarted(PokemonBattle battle, BattlePokemon pokemon, Boolean gigantamax) {
		throw new AssertionError();
	}

	@Shadow
	private static void dynamaxEnded(PokemonBattle battle, BattlePokemon pokemon) {
		throw new AssertionError();
	}

	@Inject(method = "dynamaxStarted", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void megaanim$delayStart(PokemonBattle battle, BattlePokemon pokemon, Boolean gigantamax, CallbackInfo ci) {
		if (DynamaxDetector.delayStart(battle, pokemon, () -> dynamaxStarted(battle, pokemon, gigantamax))) {
			ci.cancel();
		}
	}

	@Inject(method = "dynamaxEnded", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void megaanim$keepOrder(PokemonBattle battle, BattlePokemon pokemon, CallbackInfo ci) {
		if (DynamaxDetector.delayEnd(battle, pokemon, () -> dynamaxEnded(battle, pokemon))) {
			ci.cancel();
		}
	}
}
