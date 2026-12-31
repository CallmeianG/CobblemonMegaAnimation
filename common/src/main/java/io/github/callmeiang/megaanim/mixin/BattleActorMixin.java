package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.battles.pokemon.BattlePokemon;
import com.cobblemon.mod.common.util.DistributionUtilsKt;
import io.github.callmeiang.megaanim.detect.MegaEvolutionDetector;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * TERCER MIXIN DEL PROYECTO. Frágil: depende de un método de Cobblemon.
 *
 * <p>Sirve para que la animación empiece en cuanto el turno se cierra, sin esperar a que la batalla lo resuelva (eso
 * llega después con el evento {@code MEGA_EVOLUTION}). Cobblemon no tiene evento público para "todos eligieron".</p>
 *
 * <p>Engancha el principio de {@code BattleActor.writeShowdownResponse()}. Cobblemon solo lo llama desde
 * {@code PokemonBattle.checkForInputDispatch()}, y solo cuando <b>ningún</b> actor de la batalla tiene que elegir
 * todavía: en PvP, cuando los dos jugadores han confirmado; contra un Pokémon salvaje o un NPC, en el acto, porque
 * su IA elige enseguida. Antes se enganchaba a {@code setActionResponses}, que se llama al confirmar cada jugador, y en
 * PvP la animación empezaba aunque el rival aún no hubiera elegido.</p>
 *
 * <p>Al principio del método las respuestas siguen en {@code getResponses()} (luego se vacían). La mega va en un
 * {@link MoveActionResponse} con {@code gimmickID = "mega"} ({@code ShowdownMoveset.Gimmick.MEGA_EVOLUTION}); la
 * respuesta {@code i} corresponde al Pokémon activo {@code i} del actor.</p>
 *
 * <p>{@code require = 0}: si Cobblemon cambia el método, el juego no se cae; la animación vuelve a empezar con el
 * evento {@code MEGA_EVOLUTION}, como antes. Si se rompe, ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = BattleActor.class, remap = false)
public abstract class BattleActorMixin {

	/** Id de la mega en las respuestas de Showdown ({@code ShowdownMoveset.Gimmick.MEGA_EVOLUTION}). */
	private static final String MEGA_GIMMICK_ID = "mega";

	@Inject(method = "writeShowdownResponse", at = @At("HEAD"), remap = false, require = 0)
	private void megaanim$onTurnConfirmed(CallbackInfo ci) {
		BattleActor actor = (BattleActor) (Object) this;
		// Solo se animan jugadores, pero la mega de un NPC también cuenta: si coincide con otra, hay que hacer cola.
		ServerPlayer player = actor instanceof PlayerBattleActor playerActor ? playerActor.getEntity() : null;
		MinecraftServer server = DistributionUtilsKt.server();
		if (server == null) {
			return;
		}
		List<ShowdownActionResponse> responses = actor.getResponses();
		List<ActiveBattlePokemon> active = actor.getActivePokemon();
		for (int i = 0; i < responses.size() && i < active.size(); i++) {
			if (responses.get(i) instanceof MoveActionResponse move && MEGA_GIMMICK_ID.equals(move.getGimmickID())) {
				BattlePokemon battlePokemon = active.get(i).getBattlePokemon();
				if (battlePokemon != null) {
					MegaEvolutionDetector.onMegaConfirmed(server, player, battlePokemon);
				}
			}
		}
	}
}
