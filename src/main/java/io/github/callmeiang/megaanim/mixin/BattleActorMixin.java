package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import io.github.callmeiang.megaanim.detect.MegaEvolutionDetector;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * TERCER MIXIN DEL PROYECTO. Frágil: depende de un método de Cobblemon.
 *
 * <p>Sirve para que la animación empiece en cuanto el jugador confirma un ataque con el botón de mega, sin esperar
 * a que la batalla resuelva el turno (eso llega mucho después con el evento {@code MEGA_EVOLUTION}). Cobblemon no
 * tiene evento público para "el jugador eligió su acción".</p>
 *
 * <p>Engancha el final de {@code BattleActor.setActionResponses(List)}, al que llama
 * {@code BattleSelectActionsHandler} cuando acepta la elección; si la elección no es válida, el método lanza una
 * excepción y no se llega al final. La mega va en un {@link MoveActionResponse} con
 * {@code gimmickID = "mega"} ({@code ShowdownMoveset.Gimmick.MEGA_EVOLUTION}); la respuesta {@code i} corresponde al
 * Pokémon activo {@code i} del actor.</p>
 *
 * <p>{@code require = 0}: si Cobblemon cambia el método, el juego no se cae; la animación vuelve a empezar con el
 * evento {@code MEGA_EVOLUTION}, como antes. Si se rompe, ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = BattleActor.class, remap = false)
public abstract class BattleActorMixin {

	/** Id de la mega en las respuestas de Showdown ({@code ShowdownMoveset.Gimmick.MEGA_EVOLUTION}). */
	private static final String MEGA_GIMMICK_ID = "mega";

	@Inject(method = "setActionResponses", at = @At("RETURN"), remap = false, require = 0)
	private void megaanim$onActionsChosen(List<? extends ShowdownActionResponse> responses, CallbackInfo ci) {
		// Solo jugadores: los NPC y los Pokémon salvajes son otros tipos de actor.
		if (!((Object) this instanceof PlayerBattleActor actor)) {
			return;
		}
		ServerPlayer player = actor.getEntity();
		List<ActiveBattlePokemon> active = actor.getActivePokemon();
		if (player == null) {
			return;
		}
		for (int i = 0; i < responses.size() && i < active.size(); i++) {
			if (responses.get(i) instanceof MoveActionResponse move && MEGA_GIMMICK_ID.equals(move.getGimmickID())) {
				BattlePokemon battlePokemon = active.get(i).getBattlePokemon();
				if (battlePokemon != null) {
					MegaEvolutionDetector.onMegaChosen(player, battlePokemon);
				}
			}
		}
	}
}
