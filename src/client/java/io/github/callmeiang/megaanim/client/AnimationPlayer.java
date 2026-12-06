package io.github.callmeiang.megaanim.client;

import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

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

	private AnimationPlayer() {
	}

	/** Da una capa de animación a cada jugador del cliente, el propio y los remotos. */
	public static void registerLayer() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
				LAYER_ID, LAYER_PRIORITY, player -> new ModifierLayer<>());
	}

	/** Reproduce la animación indicada sobre el jugador. Si no existe, solo deja un aviso en el log. */
	public static void play(AbstractClientPlayer player, ResourceLocation animation) {
		IPlayable playable = PlayerAnimationRegistry.getAnimation(animation);
		if (playable == null) {
			MegaAnimMod.LOGGER.warn("Animación no encontrada: {}", animation);
			return;
		}

		// El tipo de la capa lo fija registerLayer().
		@SuppressWarnings("unchecked")
		ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) PlayerAnimationAccess
				.getPlayerAssociatedData(player)
				.get(LAYER_ID);
		if (layer == null) {
			MegaAnimMod.LOGGER.warn("El jugador {} no tiene la capa de animación", player.getScoreboardName());
			return;
		}

		// El último argumento hace el fundido aunque no hubiera ninguna animación en marcha.
		layer.replaceAnimationWithFade(
				AbstractFadeModifier.standardFadeIn(FADE_TICKS, Ease.INOUTSINE), playable.playAnimation(), true);
		MegaAnimMod.LOGGER.debug("Reproduciendo {} sobre {}", animation, player.getScoreboardName());
	}
}
