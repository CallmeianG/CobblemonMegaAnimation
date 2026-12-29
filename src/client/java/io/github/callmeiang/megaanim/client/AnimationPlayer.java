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
import dev.kosmx.playerAnim.minecraftApi.codec.AnimationCodecs;
import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;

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
	private static final int STOP_FADE_TICKS = 5;

	/** Última animación nuestra lanzada sobre cada jugador (solo se lee mientras sigue en marcha). */
	private static final Map<UUID, ResourceLocation> PLAYING = new HashMap<>();

	/** Animaciones personalizadas, que no vienen de ningún pack: las cargadas con {@link #loadCustom}. */
	private static final Map<ResourceLocation, KeyframeAnimation> CUSTOM = new HashMap<>();

	/** Duración que se asume si la animación es infinita o de un tipo que no la indica. */
	private static final int FALLBACK_DURATION_TICKS = 60;

	/**
	 * Pausa máxima en el momento clave si el servidor no avisa de que el Pokémon cambió de forma (45 s). Algo más
	 * que el peor caso del servidor: 30 s desde que se cierra el turno hasta la mega, más la pausa de MSD.
	 */
	private static final int MAX_HOLD_TICKS = 900;

	/** Altura, en bloques, alrededor de la que playerAnimator gira el cuerpo entero. */
	private static final float BODY_PIVOT = 0.7F;
	/** Escala con la que Minecraft dibuja a los jugadores y altura de los pies en su modelo, en bloques. */
	private static final float MODEL_SCALE = 0.9375F;
	private static final float MODEL_FEET = 1.501F;
	/** Distancia del hombro al codo en el modelo, en píxeles. */
	static final float ELBOW = 4.0F;

	private AnimationPlayer() {
	}

	/** Da una capa de animación a cada jugador del cliente, el propio y los remotos. */
	public static void registerLayer() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
				LAYER_ID, LAYER_PRIORITY, player -> new ModifierLayer<>());
	}

	private static IPlayable find(ResourceLocation animation) {
		KeyframeAnimation custom = CUSTOM.get(animation);
		return custom != null ? custom : PlayerAnimationRegistry.getAnimation(animation);
	}

	/**
	 * Carga la primera animación de un archivo JSON (Blockbench o Emotecraft) para poder reproducirla con ese id.
	 *
	 * @return su duración en ticks, o vacío si el archivo no tiene ninguna animación de jugador válida
	 */
	public static OptionalInt loadCustom(ResourceLocation id, byte[] json) {
		try {
			for (IPlayable playable : AnimationCodecs.deserialize("json", () -> new ByteArrayInputStream(json))) {
				if (playable instanceof KeyframeAnimation keyframes && keyframes.getLength() > 0) {
					CUSTOM.put(id, keyframes);
					// Un bucle no se acaba solo: se le dan al menos 5 s, y luego lo corta quien lo lanzó.
					return OptionalInt.of(keyframes.isInfinite() ? Math.max(100, keyframes.getLength()) : keyframes.getLength());
				}
			}
		} catch (RuntimeException e) {
			MegaAnimMod.LOGGER.warn("Animación personalizada no válida ({}): {}", id, e.toString());
		}
		return OptionalInt.empty();
	}

	/** Olvida las animaciones personalizadas (al salir del servidor). */
	public static void clearCustom() {
		CUSTOM.clear();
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
		IPlayable playable = find(animation);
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
			toPlay = new HoldAtTick(keyframes, HoldMotion.of(animation), startTick, holdTick, loopFromTick);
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
		PLAYING.put(player.getUUID(), animation);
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

	/** @return la animación nuestra que está en marcha sobre el jugador, o {@code null} si no hay ninguna */
	public static ResourceLocation currentAnimation(AbstractClientPlayer player) {
		return isPlaying(player) ? PLAYING.get(player.getUUID()) : null;
	}

	/** @return por qué tick va la animación en marcha (con la fracción del fotograma), o -1 si no se sabe */
	public static float currentTime(AbstractClientPlayer player, float partialTicks) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		IAnimation animation = layer == null ? null : layer.getAnimation();
		if (animation instanceof HoldAtTick hold) {
			return hold.time(partialTicks);
		}
		if (animation instanceof KeyframeAnimationPlayer keyframes) {
			return keyframes.getTick() + partialTicks;
		}
		return -1.0F;
	}

	/** @return si nuestra animación sigue en marcha sobre el jugador (también mientras está en pausa) */
	public static boolean isPlaying(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		return layer != null && layer.isActive();
	}

	/**
	 * Dónde está ahora el activador según la animación en marcha. Se calcula para el final del tick que empieza: las
	 * partículas se dibujan entre su posición anterior y la nueva, y así van a la par que el cuerpo.
	 *
	 * @return derecha, arriba y delante, en bloques respecto a los pies del jugador, o {@code null} sin animación
	 */
	public static Vec3 anchorPosition(AbstractClientPlayer player, ActivatorAnchor anchor) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		return layer == null || !layer.isActive() ? null : anchorPosition(layer, 1.0F, anchor);
	}

	/** @return lo mismo en un tick concreto de la animación, o {@code null} si no se puede saber */
	public static Vec3 anchorPositionAt(ResourceLocation animation, int tick, ActivatorAnchor anchor) {
		return find(animation) instanceof KeyframeAnimation keyframes
				? anchorPosition(new KeyframeAnimationPlayer(keyframes, tick), 0.0F, anchor) : null;
	}

	/** @return lo mismo en un momento entre dos ticks, para dibujar con suavidad */
	public static Vec3 anchorPositionAt(ResourceLocation animation, float time, ActivatorAnchor anchor) {
		int tick = Math.max(0, (int) time);
		return find(animation) instanceof KeyframeAnimation keyframes
				? anchorPosition(new KeyframeAnimationPlayer(keyframes, tick), Math.max(0.0F, time - tick), anchor) : null;
	}

	/** @return cuánto gira el cuerpo entero hacia su derecha en ese momento de la animación, en grados */
	public static float bodyTurnAt(ResourceLocation animation, float time) {
		int tick = Math.max(0, (int) time);
		if (!(find(animation) instanceof KeyframeAnimation keyframes)) {
			return 0.0F;
		}
		float tickDelta = Math.max(0.0F, time - tick);
		KeyframeAnimationPlayer player = new KeyframeAnimationPlayer(keyframes, tick);
		player.setupAnim(tickDelta);
		return -player.get3DTransform("body", TransformType.ROTATION, tickDelta, Vec3f.ZERO).getY() * (180.0F / (float) Math.PI);
	}

	/** Repite las transformaciones con las que se dibuja el jugador: las de playerAnimator y las del modelo. */
	private static Vec3 anchorPosition(IAnimation animation, float tickDelta, ActivatorAnchor anchor) {
		animation.setupAnim(tickDelta);
		Vec3f move = animation.get3DTransform("body", TransformType.POSITION, tickDelta, Vec3f.ZERO);
		Vec3f turn = animation.get3DTransform("body", TransformType.ROTATION, tickDelta, Vec3f.ZERO);
		Vec3f pivot = animation.get3DTransform(anchor.part, TransformType.POSITION, tickDelta,
				new Vec3f(anchor.pivotX, anchor.pivotY, anchor.pivotZ));
		Vec3f limb = animation.get3DTransform(anchor.part, TransformType.ROTATION, tickDelta, Vec3f.ZERO);
		Matrix4f matrix = new Matrix4f()
				.translate(move.getX(), move.getY() + BODY_PIVOT, move.getZ())
				.rotateZ(turn.getZ()).rotateY(turn.getY()).rotateX(turn.getX())
				.translate(0.0F, -BODY_PIVOT, 0.0F)
				.scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE)
				.translate(0.0F, -MODEL_FEET, 0.0F)
				.scale(1.0F / 16.0F)
				.translate(pivot.getX(), pivot.getY(), pivot.getZ())
				.rotateZ(limb.getZ()).rotateY(limb.getY()).rotateX(limb.getX());
		if (anchor.followsElbow()) {
			matrix.translate(0.0F, ELBOW, 0.0F)
					.rotate(elbow(animation, anchor.part, tickDelta))
					.translate(0.0F, -ELBOW, 0.0F);
		}
		Vector3f point = matrix.transformPosition(new Vector3f(anchor.x, anchor.y, anchor.z));
		return new Vec3(point.x, point.y, -point.z);
	}

	/** @return cuánto dobla el codo nuestra animación en este fotograma, o {@code null} si no lo dobla */
	static Quaternionf elbow(AbstractClientPlayer player, HumanoidArm side, float partialTicks) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer == null || !layer.isActive()) {
			return null;
		}
		layer.setupAnim(partialTicks);
		return elbow(layer, side == HumanoidArm.RIGHT ? "rightArm" : "leftArm", partialTicks);
	}

	/** En las flexiones de playerAnimator, X es la dirección del eje e Y el ángulo. */
	private static Quaternionf elbow(IAnimation animation, String part, float tickDelta) {
		Vec3f bend = animation.get3DTransform(part, TransformType.BEND, tickDelta, Vec3f.ZERO);
		return new Quaternionf().rotationAxis(bend.getY(), (float) Math.cos(bend.getX()), 0.0F, (float) -Math.sin(bend.getX()));
	}

	/** Corta nuestra animación sobre el jugador, si tiene alguna. */
	public static void stop(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer != null) {
			layer.setAnimation(null);
		}
	}

	/** Lo mismo, pero volviendo con suavidad a la postura normal. */
	public static void stopSmoothly(AbstractClientPlayer player) {
		ModifierLayer<IAnimation> layer = layerOf(player);
		if (layer != null && layer.isActive()) {
			layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(STOP_FADE_TICKS, Ease.INOUTSINE), null);
			PLAYING.remove(player.getUUID());
		}
	}

	/**
	 * Envuelve una animación para la pausa del momento clave ({@code holdTick}), que dura hasta {@link #release()}:
	 * <ul>
	 *   <li>Sin bucle: se queda en la pose exacta de {@code holdTick} (deja de pasarle ticks e interpolar).</li>
	 *   <li>Con bucle ({@code loopFromTick}): repite el tramo {@code loopFromTick..holdTick}.</li>
	 *   <li>En los dos casos suma encima el movimiento de espera del accesorio ({@link HoldMotion}).</li>
	 * </ul>
	 * Al soltarla, ese movimiento se apaga en unos ticks y la animación sigue hasta el final. Por seguridad se suelta
	 * sola pasados {@link #MAX_HOLD_TICKS}, por si el aviso del servidor no llega.
	 */
	private static final class HoldAtTick extends AbstractModifier {

		/** Ticks en que el movimiento de espera aparece al llegar a la pausa y desaparece al soltarla. */
		private static final float SWAY_RAMP_TICKS = 6.0F;
		/** La posición de {@code body} va en bloques: 1 bloque = 16 píxeles. */
		private static final float PIXELS_PER_BLOCK = 16.0F;

		private final HoldMotion motion;
		private final KeyframeAnimation keyframes;
		private final int holdTick;
		private final int loopFromTick;
		private int tick;
		private boolean reachedHold;
		private boolean released;
		private int heldTicks;
		/** Ticks desde que empezó la pausa; marca el ritmo del movimiento de espera y sigue contando mientras se apaga. */
		private int swayTicks;
		/** Intensidad del movimiento de espera (0 a 1); sube al llegar a la pausa y baja al soltarla. */
		private float swayWeight;

		private HoldAtTick(KeyframeAnimation keyframes, HoldMotion motion, int startTick, int holdTick,
						   int loopFromTick) {
			this.motion = motion;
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

		/** Tick actual, con la fracción del fotograma salvo cuando está parada en la pose. */
		private float time(float partialTicks) {
			return frozen() ? tick : tick + partialTicks;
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
			HoldMotion.Pose pose = new HoldMotion.Pose();
			motion.move(pose, swayTicks + tickDelta);
			if (type == TransformType.POSITION && modelName.equals("body")) {
				return value.add(new Vec3f(0.0F, -pose.bodyDropPixels / PIXELS_PER_BLOCK * swayWeight, 0.0F));
			}
			if (type == TransformType.BEND) {
				float bend = switch (modelName) {
					case "rightLeg" -> pose.rightKnee;
					case "leftLeg" -> pose.leftKnee;
					case "rightArm" -> pose.rightElbow;
					default -> 0.0F;
				};
				// En las flexiones, X es el eje e Y el ángulo.
				return value.add(new Vec3f(0.0F, (float) Math.toRadians(bend * swayWeight), 0.0F));
			}
			if (type != TransformType.ROTATION) {
				return value;
			}
			return switch (modelName) {
				case "body" -> addDegrees(value, pose.body);
				case "torso" -> addDegrees(value, pose.torso);
				case "head" -> addDegrees(value, pose.head);
				case "rightArm" -> addDegrees(value, pose.rightArm);
				case "leftArm" -> addDegrees(value, pose.leftArm);
				case "rightLeg" -> addDegrees(value, pose.rightLeg);
				case "leftLeg" -> addDegrees(value, pose.leftLeg);
				default -> value;
			};
		}

		private Vec3f addDegrees(Vec3f value, float[] degrees) {
			return value.add(new Vec3f((float) Math.toRadians(degrees[0] * swayWeight),
					(float) Math.toRadians(degrees[1] * swayWeight), (float) Math.toRadians(degrees[2] * swayWeight)));
		}
	}

	// El tipo de la capa lo fija registerLayer().
	@SuppressWarnings("unchecked")
	private static ModifierLayer<IAnimation> layerOf(AbstractClientPlayer player) {
		return (ModifierLayer<IAnimation>) PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
	}
}
