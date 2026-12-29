package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.admin.Restrictions;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Lado servidor de la red del mod: registro de paquetes y envío. */
public final class MegaAnimNetworking {

	/** Duración que se asume cuando no se conoce la de la animación (10 s). */
	public static final int FALLBACK_DURATION_TICKS = 200;

	private MegaAnimNetworking() {
	}

	/**
	 * Registra los paquetes y el seguimiento de animaciones en curso. Debe llamarse en el init común:
	 * los paquetes los necesitan servidor y cliente.
	 */
	public static void register() {
		PayloadTypeRegistry.playS2C().register(PlayAnimationPayload.TYPE, PlayAnimationPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ReleaseHoldPayload.TYPE, ReleaseHoldPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(TeraEffectsPayload.TYPE, TeraEffectsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(DynamaxEffectsPayload.TYPE, DynamaxEffectsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ZMoveEffectsPayload.TYPE, ZMoveEffectsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(AnimationGroupPayload.TYPE, AnimationGroupPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(CustomAnimationPayload.TYPE, CustomAnimationPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(StopAnimationPayload.TYPE, StopAnimationPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(RestrictionsPayload.TYPE, RestrictionsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playS2C().register(ChangeSettingsPayload.TYPE, ChangeSettingsPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(SettingsReportPayload.TYPE, SettingsReportPayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(BattleEndChoicePayload.TYPE, BattleEndChoicePayload.STREAM_CODEC);
		PayloadTypeRegistry.playC2S().register(TestAnimationRequestPayload.TYPE, TestAnimationRequestPayload.STREAM_CODEC);
		ActiveAnimations.register();
	}

	/**
	 * Pide al propio jugador, y a todos los que lo tienen cargado, que reproduzcan una animación sobre él.
	 * Quien empiece a verlo mientras dura la recibirá desde el punto en que vaya. No se manda nada si este jugador tiene
	 * restringidas las animaciones de ese apartado ({@link Restrictions}), ni a quien las tenga restringidas.
	 *
	 * @param group             apartado del menú: el del activador, aunque la animación sea la de broma
	 * @param keyTick           tick del momento clave, o {@link PlayAnimationPayload#NO_TICK}
	 * @param loopFromTick      durante la pausa, repetir desde este tick hasta {@code keyTick}, o
	 *                          {@link PlayAnimationPayload#NO_TICK} para quedarse en la pose
	 * @param holdAtKey         quedarse en la pose de {@code keyTick} hasta {@link #releaseHold}
	 * @param expectedHoldTicks cuánto se espera que dure esa pausa (informativo)
	 * @param activatorPosition dónde está el activador en la pose clave (para la esfera de luz), o vacío
	 */
	public static void broadcast(ServerPlayer player, AnimationGroup group, ResourceLocation animation, int durationTicks, int keyTick,
								 int loopFromTick, boolean holdAtKey, int expectedHoldTicks,
								 Optional<Vec3> activatorPosition) {
		if (Restrictions.blocksAnimations(player, group)) {
			ActiveAnimations.stopped(player); // para que tampoco salgan los efectos que la acompañan
			return;
		}
		boolean hold = holdAtKey && keyTick >= 0;
		ActiveAnimations.started(player, group, animation, durationTicks, keyTick, loopFromTick, hold, expectedHoldTicks,
				activatorPosition);
		// Delante de cada animación, su apartado del menú: el cliente decide con él qué enseña.
		sendToViewers(player, group, new AnimationGroupPayload(player.getUUID(), group.id()));
		sendToViewers(player, group, new PlayAnimationPayload(player.getUUID(), animation, 0, keyTick, loopFromTick, hold,
				expectedHoldTicks, activatorPosition));
	}

	/**
	 * Lo mismo para una animación sin momento clave ni activador (victorias y derrotas).
	 *
	 * @param file archivo de la animación, si es personalizada: va delante, para quien no la tenga
	 */
	public static void broadcastSimple(ServerPlayer player, AnimationGroup group, ResourceLocation animation, int durationTicks,
									   Optional<byte[]> file) {
		if (Restrictions.blocksAnimations(player, group)) {
			return;
		}
		file.ifPresent(bytes -> sendToViewers(player, group, new CustomAnimationPayload(animation, bytes)));
		broadcast(player, group, animation, durationTicks, PlayAnimationPayload.NO_TICK, PlayAnimationPayload.NO_TICK, false, 0,
				Optional.empty());
		ActiveAnimations.attachFile(player, file);
	}

	/** Corta la animación en marcha de este jugador. */
	public static void stop(ServerPlayer player) {
		sendToViewers(player, ActiveAnimations.groupOf(player).orElse(AnimationGroup.OTHER), new StopAnimationPayload(player.getUUID()));
		ActiveAnimations.stopped(player);
	}

	/** Corta la animación en marcha si le acaban de restringir las de su apartado. */
	public static void stopIfBlocked(ServerPlayer player) {
		if (ActiveAnimations.groupOf(player).filter(group -> Restrictions.blocksAnimations(player, group)).isPresent()) {
			stop(player);
		}
	}

	/** Suelta la pausa de la animación de este jugador, para que termine. Sin pausa en curso, no hace nada. */
	public static void releaseHold(ServerPlayer player) {
		if (ActiveAnimations.released(player)) {
			sendToViewers(player, new ReleaseHoldPayload(player.getUUID()));
		}
	}

	/** Datos de la tera para los efectos; se envía justo después de {@link #broadcast} de su animación. */
	public static void broadcastTeraEffects(ServerPlayer player, String teraType, int pokemonEntityId) {
		sendToViewers(player, new TeraEffectsPayload(player.getUUID(), teraType, pokemonEntityId));
	}

	/** Datos del Dinamax para los efectos; se envía justo después de {@link #broadcast} de su animación. */
	public static void broadcastDynamaxEffects(ServerPlayer player, ResourceLocation ball, int pokemonEntityId) {
		sendToViewers(player, new DynamaxEffectsPayload(player.getUUID(), ball, pokemonEntityId));
	}

	/** Datos del movimiento Z para los efectos; se envía justo después de {@link #broadcast} de su animación. */
	public static void broadcastZMoveEffects(ServerPlayer player, String crystalType, int pokemonEntityId) {
		sendToViewers(player, new ZMoveEffectsPayload(player.getUUID(), crystalType, pokemonEntityId));
	}

	/** Lo que acompaña a la animación en marcha. Si no hay ninguna, porque el jugador las tiene restringidas, no se manda. */
	private static void sendToViewers(ServerPlayer player, CustomPacketPayload payload) {
		ActiveAnimations.groupOf(player).ifPresent(group -> sendToViewers(player, group, payload));
	}

	private static void sendToViewers(ServerPlayer player, AnimationGroup group, CustomPacketPayload payload) {
		// PlayerLookup.tracking no garantiza incluir al propio jugador: se añade aparte,
		// y al usar un conjunto nadie recibe el paquete dos veces.
		Set<ServerPlayer> recipients = new HashSet<>(PlayerLookup.tracking(player));
		recipients.add(player);

		for (ServerPlayer recipient : recipients) {
			if (!Restrictions.blocksAnimations(recipient, group)) {
				send(recipient, payload);
			}
		}
	}

	/** Envía el paquete. A los clientes sin el mod no se les envía nada. */
	public static void send(ServerPlayer recipient, CustomPacketPayload payload) {
		if (ServerPlayNetworking.canSend(recipient, payload.type())) {
			ServerPlayNetworking.send(recipient, payload);
		}
	}
}
