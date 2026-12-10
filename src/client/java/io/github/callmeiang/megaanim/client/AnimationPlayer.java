package io.github.callmeiang.megaanim.client;

import dev.kosmx.playerAnim.api.IPlayable;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.core.util.Vec3f;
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

	/**
	 * Pausa máxima en el momento clave si el servidor no avisa de que el Pokémon cambió de forma (65 s). Algo más
	 * que el límite del servidor desde la elección de la mega (60 s), que incluye esperar al rival.
	 */
	private static final int MAX_HOLD_TICKS = 1300;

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
	 * @param holdTick     tick en el que esperar hasta {@link #release}, o negativo para no pararse
	 * @param loopFromTick durante esa espera, repetir desde este tick hasta {@code holdTick}; negativo = quedarse
	 *                     quieta en la pose
	 * @return duración en ticks de la animación (sin contar la pausa), o vacío si no se ha reproducido nada
	 */
	public static OptionalInt play(AbstractClientPlayer player, ResourceLocation animation, int startTick,
								   int holdTick, int loopFromTick) {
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

		// Los formatos que no son KeyframeAnimation no permiten saltar a un tick ni pararse en uno:
		// empiezan desde 0 y no se paran.
		IAnimation toPlay;
		if (keyframes != null && holdTick >= 0) {
			toPlay = new HoldAtTick(keyframes, startTick, holdTick, loopFromTick);
		} else if (keyframes != null) {
			toPlay = new KeyframeAnimationPlayer(keyframes, startTick);
		} else {
			toPlay = playable.playAnimation();
		}

		if (startTick > 0) {
			layer.setAnimation(toPlay); // se llega a mitad: sin fundido
		} else {
			// El último argumento hace el fundido aunque no hubiera ninguna animación en marcha.
			layer.replaceAnimationWithFade(
					AbstractFadeModifier.standardFadeIn(FADE_TICKS, Ease.INOUTSINE), toPlay, true);
		}
		MegaAnimMod.LOGGER.debug("Reproduciendo {} sobre {} desde el tick {}",
				animation, player.getScoreboardName(), startTick);
		return OptionalInt.of(finite ? keyframes.getLength() : FALLBACK_DURATION_TICKS);
	}

	/** Suelta la pausa en el momento clave: la animación sigue hasta el final. Sin pausa, no hace nada. */
	public static void release(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer != null && layer.getAnimation() instanceof HoldAtTick hold) {
			hold.release();
		}
	}

	/** @return si nuestra animación sigue en marcha sobre el jugador (también mientras está en pausa) */
	public static boolean isPlaying(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		return layer != null && layer.isActive();
	}

	/** Corta nuestra animación sobre el jugador, si tiene alguna. */
	public static void stop(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer != null) {
			layer.setAnimation(null);
		}
	}

	/**
	 * Envuelve una animación para la pausa del momento clave ({@code holdTick}), que dura hasta {@link #release()}:
	 * <ul>
	 *   <li>Sin bucle: se queda en la pose exacta de {@code holdTick} (deja de pasarle ticks e interpolar).</li>
	 *   <li>Con bucle ({@code loopFromTick}): repite el tramo {@code loopFromTick..holdTick}.</li>
	 *   <li>En los dos casos suma encima un tambaleo rítmico, como la guardia de los juegos de pelea clásicos: el
	 *       cuerpo baja y sube, el torso y la cabeza acompañan y los brazos se mecen un poco. La pose no cambia.</li>
	 * </ul>
	 * Al soltarla, el tambaleo se apaga en unos ticks y la animación sigue hasta el final. Por seguridad se suelta
	 * sola pasados {@link #MAX_HOLD_TICKS}, por si el aviso del servidor no llega.
	 */
	private static final class HoldAtTick extends AbstractModifier {

		/** Un rebote cada 16 ticks (0,8 s). */
		private static final float SWAY_PERIOD_TICKS = 16.0F;
		/** Ticks en que el tambaleo aparece al llegar a la pausa y desaparece al soltarla. */
		private static final float SWAY_RAMP_TICKS = 6.0F;
		/** Bajada del cuerpo: 0,8 píxeles (la posición de {@code body} va en bloques: 1 bloque = 16 píxeles). */
		private static final float BODY_DROP_BLOCKS = 0.8F / 16.0F;
		private static final float TORSO_LEAN_RAD = (float) Math.toRadians(3.0);
		private static final float HEAD_NOD_RAD = (float) Math.toRadians(2.0);
		private static final float ARM_SWING_RAD = (float) Math.toRadians(4.0);

		private final KeyframeAnimation keyframes;
		private final int holdTick;
		private final int loopFromTick;
		private int tick;
		private boolean reachedHold;
		private boolean released;
		private int heldTicks;
		/** Ticks desde que empezó la pausa; marca el ritmo del tambaleo y sigue contando mientras se apaga. */
		private int swayTicks;
		/** Intensidad del tambaleo (0 a 1); sube al llegar a la pausa y baja al soltarla. */
		private float swayWeight;

		private HoldAtTick(KeyframeAnimation keyframes, int startTick, int holdTick, int loopFromTick) {
			this.keyframes = keyframes;
			this.holdTick = holdTick;
			// Un bucle solo vale si empieza antes del tick de la pausa.
			this.loopFromTick = loopFromTick >= 0 && loopFromTick < holdTick ? loopFromTick : -1;
			this.tick = startTick;
			setAnim(new KeyframeAnimationPlayer(keyframes, startTick));
			if (startTick >= holdTick) {
				// Se llega durante la pausa (otro jugador que entra en el alcance).
				reachedHold = true;
				if (this.loopFromTick >= 0) {
					restartAt(this.loopFromTick);
				}
			}
		}

		private void release() {
			released = true;
		}

		private boolean inHold() {
			return reachedHold && !released;
		}

		/** Quieta en la pose: en pausa y sin bucle. */
		private boolean frozen() {
			return inHold() && loopFromTick < 0;
		}

		private void restartAt(int startTick) {
			setAnim(new KeyframeAnimationPlayer(keyframes, startTick));
			tick = startTick;
		}

		@Override
		public void tick() {
			if (inHold() && ++heldTicks >= MAX_HOLD_TICKS) {
				released = true;
			}
			float target = inHold() ? 1.0F : 0.0F;
			swayWeight += Math.signum(target - swayWeight) * Math.min(1.0F / SWAY_RAMP_TICKS, Math.abs(target - swayWeight));
			if (swayWeight > 0.0F) {
				swayTicks++;
			}

			if (frozen()) {
				return;
			}
			super.tick();
			tick++;
			if (!released && tick >= holdTick) {
				reachedHold = true;
				if (loopFromTick >= 0) {
					restartAt(loopFromTick);
				}
			}
		}

		@Override
		public void setupAnim(float tickDelta) {
			super.setupAnim(frozen() ? 0.0F : tickDelta);
		}

		@Override
		public Vec3f get3DTransform(String modelName, TransformType type, float tickDelta, Vec3f value0) {
			Vec3f value = super.get3DTransform(modelName, type, frozen() ? 0.0F : tickDelta, value0);
			if (swayWeight <= 0.0F) {
				return value;
			}
			double phase = 2.0 * Math.PI * (swayTicks + tickDelta) / SWAY_PERIOD_TICKS;
			// 0 arriba, 1 abajo: baja y sube suave, sin quedarse nunca por encima de la pose.
			float down = (float) (1.0 - Math.cos(phase)) / 2.0F * swayWeight;
			if (type == TransformType.POSITION && modelName.equals("body")) {
				return value.add(new Vec3f(0.0F, -BODY_DROP_BLOCKS * down, 0.0F));
			}
			if (type == TransformType.ROTATION) {
				switch (modelName) {
					case "torso" -> value = value.add(new Vec3f(TORSO_LEAN_RAD * down, 0.0F, 0.0F));
					case "head" -> value = value.add(new Vec3f(HEAD_NOD_RAD * down, 0.0F, 0.0F));
					// Los brazos suben un poco cuando el cuerpo baja (X negativo = hacia arriba/delante).
					case "rightArm", "leftArm" -> value = value.add(new Vec3f(-ARM_SWING_RAD * down, 0.0F, 0.0F));
					default -> {
					}
				}
			}
			return value;
		}
	}
	// El tipo de la capa lo fija registerLayer().
	@SuppressWarnings("unchecked")
	private static ModifierLayer<IAnimation> layerOf(AbstractClientPlayer player) {
		return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
	}
}
