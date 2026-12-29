package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.api.battles.interpreter.BattleMessage;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.interpreter.instructions.ZPowerInstruction;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import io.github.callmeiang.megaanim.detect.ZMoveDetector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SEXTO MIXIN DEL PROYECTO. Frágil: depende de una clase de Cobblemon (no de Mega Showdown).
 *
 * <p>Sirve para que la animación del movimiento Z se vea antes que el aura de Mega Showdown, que empieza en el mismo
 * instante en que Cobblemon emite {@code ZPOWER_USED}. Es el mismo caso que {@link TerastallizeInstructionMixin}: la
 * instrucción pone el poder Z en la cola de la batalla y, justo antes, {@link ZMoveDetector#beforeZMove} pone en esa cola
 * la animación con su espera. No se cambia nada de lo que hace la instrucción.</p>
 *
 * <p>{@code require = 0}: si Cobblemon cambia el método, el juego no se cae; la animación empieza a la vez que el aura,
 * con el evento. Ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = ZPowerInstruction.class, remap = false)
public abstract class ZPowerInstructionMixin {

	@Shadow
	@Final
	private BattleMessage message;

	@Inject(method = "invoke", at = @At("HEAD"), remap = false, require = 0)
	private void megaanim$beforeZMove(PokemonBattle battle, CallbackInfo ci) {
		BattlePokemon pokemon = message.battlePokemon(0, battle);
		if (pokemon != null) {
			ZMoveDetector.beforeZMove(battle, pokemon);
		}
	}
}
