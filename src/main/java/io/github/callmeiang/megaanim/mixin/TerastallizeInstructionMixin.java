package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.api.battles.interpreter.BattleMessage;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.interpreter.instructions.TerastallizeInstruction;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import io.github.callmeiang.megaanim.detect.TeraDetector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CUARTO MIXIN DEL PROYECTO. Frágil: depende de una clase de Cobblemon (no de Mega Showdown).
 *
 * <p>Sirve para que la animación de la Teraesfera se vea antes que el cristal. Mega Showdown empieza su cristal en el
 * mismo instante en que Cobblemon emite {@code TERASTALLIZATION}, y ese evento no se puede retrasar.</p>
 *
 * <p>{@code TerastallizeInstruction.invoke} no teracristaliza en el acto: pone la tera en la cola de acciones de la
 * batalla. Aquí, justo antes, {@link TeraDetector#beforeTera} pone en esa misma cola (API pública) la animación con su
 * espera. No se cambia nada de lo que hace la instrucción.</p>
 *
 * <p>{@code require = 0}: si Cobblemon cambia el método, el juego no se cae; la animación vuelve a empezar a la vez
 * que el cristal, con el evento. Ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = TerastallizeInstruction.class, remap = false)
public abstract class TerastallizeInstructionMixin {

	@Shadow
	@Final
	private BattleMessage message;

	@Inject(method = "invoke", at = @At("HEAD"), remap = false, require = 0)
	private void megaanim$beforeTera(PokemonBattle battle, CallbackInfo ci) {
		BattlePokemon pokemon = message.battlePokemon(0, battle);
		if (pokemon != null) {
			TeraDetector.beforeTera(battle, pokemon);
		}
	}
}
