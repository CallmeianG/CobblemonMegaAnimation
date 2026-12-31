package io.github.callmeiang.megaanim.selector;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * Dado de la animación de broma, de {@value #SIDES} caras: si sale {@value #JOKE_NUMBER}, se reproduce la broma en vez
 * de la animación del activador. Vale para cualquier activador.
 *
 * <p>Va aparte de {@link AnimationDice}: se tira antes, no recuerda la tirada anterior (la broma puede repetirse) y, si
 * sale, el otro dado no gasta la suya. Cada mecánica tiene su broma ({@link ActivatorAnimations#jokeId}); sin ese
 * archivo de datos, no hay broma.</p>
 */
public final class JokeDice {

	private static final int SIDES = 100;
	private static final int JOKE_NUMBER = 67;

	private JokeDice() {
	}

	/**
	 * Tira los dados que tocan. Llamar solo cuando la animación se va a reproducir.
	 *
	 * @param entry entrada del activador equipado
	 * @return la broma o, si no sale, lo que diga {@link AnimationDice}
	 */
	public static ActivatorAnimation roll(ServerPlayer player, ActivatorAnimation entry) {
		Optional<ActivatorAnimation> joke = ActivatorAnimations.joke(entry.mechanic());
		if (joke.isPresent()) {
			int number = 1 + player.getRandom().nextInt(SIDES);
			MegaAnimMod.LOGGER.info("Dado de broma para {}: sale {} de {}", player.getGameProfile().getName(), number, SIDES);
			if (number == JOKE_NUMBER) {
				return joke.get();
			}
		}
		return AnimationDice.roll(player, entry);
	}
}
