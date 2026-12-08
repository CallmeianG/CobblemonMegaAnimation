package io.github.callmeiang.megaanim.client;

import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.OptionalInt;

/**
 * Reproduce animaciones sobre jugadores.
 *
 * <p>Es la <b>única</b> clase del proyecto que usa playerAnimator, para poder cambiar de librería
 * sin tocar el resto del código.</p>
 */
public final class AnimationPlayer {

	private static final ResourceLocation LAYER_ID =
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "mega_layer");

	/** Prioridad alta: nuestra animación se aplica por encima de las capas con prioridad menor. */
	private static final int LAYER_PRIORITY = 2000;

	private static final int FADE_TICKS = 3;

	/** Duración que se asume si la animación es infinita o de un tipo que no la indica. */
	private static final int FALLBACK_DURATION_TICKS = 60;

	private AnimationPlayer() {
	}

	/** Da una capa de animación a cada jugador del cliente, el propio y los remotos. */
	public static void registerLayer() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
				LAYER_ID, LAYER_PRIORITY, player -> new ModifierLayer<>());
	}

	/**
	 * Reproduce la animación indicada sobre el jugador. Si no existe, solo deja un aviso en el log.
	 *
	 * @param startTick tick desde el que empezar (0 = desde el principio, con fundido de entrada)
	 * @return duración en ticks de la animación, o vacío si no se ha reproducido nada
	 */
	public static OptionalInt play(AbstractClientPlayer player, ResourceLocation animation, int startTick) {
		IPlayable playable = PlayerAnimationRegistry.getAnimation(animation);
		if (playable == null) {
			MegaAnimMod.LOGGER.warn("Animación no encontrada: {}", animation);
			return OptionalInt.empty();
		}

		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer == null) {
			MegaAnimMod.LOGGER.warn("El jugador {} no tiene la capa de animación", player.getScoreboardName());
			return OptionalInt.empty();
		}

		KeyframeAnimation keyframes = playable instanceof KeyframeAnimation k ? k : null;
		boolean finite = keyframes != null && !keyframes.isInfinite();
		if (finite && startTick >= keyframes.getLength()) {
			return OptionalInt.empty(); // se llegó cuando ya había terminado
		}

		if (startTick > 0) {
			// Se llega a mitad: sin fundido. Los formatos que no son KeyframeAnimation no permiten
			// saltar a un tick, así que empiezan desde 0.
			layer.setAnimation(keyframes != null
					? new KeyframeAnimationPlayer(keyframes, startTick)
					: playable.playAnimation());
		} else {
			// El último argumento hace el fundido aunque no hubiera ninguna animación en marcha.
			layer.replaceAnimationWithFade(
					AbstractFadeModifier.standardFadeIn(FADE_TICKS, Ease.INOUTSINE), playable.playAnimation(), true);
		}
		MegaAnimMod.LOGGER.debug("Reproduciendo {} sobre {} desde el tick {}",
				animation, player.getScoreboardName(), startTick);
		return OptionalInt.of(finite ? keyframes.getLength() : FALLBACK_DURATION_TICKS);
	}

	/** Corta nuestra animación sobre el jugador, si tiene alguna. */
	public static void stop(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer != null) {
			layer.setAnimation(null);
		}
	}

	// El tipo de la capa lo fija registerLayer().
	@SuppressWarnings("unchecked")
	private static ModifierLayer<IAnimation> layerOf(AbstractClientPlayer player) {
		return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
	}
}
