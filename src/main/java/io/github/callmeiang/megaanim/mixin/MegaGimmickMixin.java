package io.github.callmeiang.megaanim.mixin;

import com.cobblemon.mod.common.pokemon.Pokemon;
import com.github.yajatkaul.mega_showdown.gimmick.MegaGimmick;
import io.github.callmeiang.megaanim.detect.MegaEvolutionDetector;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin de Mega Showdown (hay otros dos: {@code BattleActorMixin} y, en el cliente, {@code CameraMixin}).
 * Frágil por definición: depende de un método de Mega Showdown.
 *
 * <p>Mega Showdown no tiene evento público para la mega fuera de batalla. Esta clase engancha el
 * final de {@code MegaGimmick.megaEvolve(Pokemon)}, al que llegan la rueda de interacción, el cambio de
 * objeto y el paso al PC (a través de {@code megaToggle}). La mega en batalla usa otro método
 * ({@code megaEvolveInBattle}) y se detecta con el evento de Cobblemon, así que no hay avisos dobles.</p>
 *
 * <p>{@code megaEvolve} puede salir sin hacer nada (p. ej. sin Mega Piedra), por eso se comprueba
 * {@code isMega} al final. {@code require = 0}: si una versión futura de MSD cambia el método,
 * el juego no se cae; solo se deja de detectar la mega fuera de batalla.</p>
 *
 * <p>Si se rompe, ver la sección 5 de {@code docs/research.md}.</p>
 */
@Mixin(value = MegaGimmick.class, remap = false)
public abstract class MegaGimmickMixin {

	@Inject(method = "megaEvolve", at = @At("TAIL"), remap = false, require = 0)
	private static void megaanim$onMegaEvolve(Pokemon pokemon, CallbackInfo ci) {
		if (!MegaGimmick.isMega(pokemon)) {
			return;
		}
		ServerPlayer owner = pokemon.getOwnerPlayer();
		if (owner != null) {
			MegaEvolutionDetector.onMegaEvolved(owner, pokemon, false);
		}
	}
}
