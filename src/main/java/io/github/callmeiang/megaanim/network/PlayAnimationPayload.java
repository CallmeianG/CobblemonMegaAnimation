package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/**
 * Paquete servidor → cliente: "reproduce esta animación sobre este jugador".
 *
 * @param playerId          UUID del jugador que se anima (no tiene por qué ser quien recibe el paquete)
 * @param animation         id de la animación, {@code <modid>:<campo "name" del JSON>}
 * @param startTick         tick desde el que reproducirla; 0 = desde el principio, mayor si se llega a mitad
 * @param keyTick           tick del momento clave ({@code transform_at_tick}), o {@link #NO_TICK}
 * @param loopFromTick      durante la pausa, repetir el tramo {@code loopFromTick..keyTick} en vez de quedarse
 *                          quieta ({@code hold_loop_from_tick}), o {@link #NO_TICK}
 * @param holdAtKey         si la animación debe esperar en el momento clave hasta que llegue un
 *                          {@link ReleaseHoldPayload} (el Pokémon terminó de transformarse)
 * @param expectedHoldTicks cuánto se espera que dure esa pausa; informativo: la cámara ya no lo usa, 0 si no se
 *                          sabe
 * @param activatorPosition dónde está el activador en la pose clave ({@code activator_position}: derecha, arriba,
 *                          delante, en bloques desde los pies); ahí se forma la esfera de luz
 */
public record PlayAnimationPayload(UUID playerId, ResourceLocation animation, int startTick, int keyTick,
								   int loopFromTick, boolean holdAtKey, int expectedHoldTicks,
								   Optional<Vec3> activatorPosition)
		implements CustomPacketPayload {

	/** Valor de {@code keyTick} o {@code loopFromTick} cuando no hay. */
	public static final int NO_TICK = -1;

	public static final CustomPacketPayload.Type<PlayAnimationPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "play_animation"));

	// Escrito a mano: StreamCodec.composite admite como mucho 6 campos en 1.21.1 y aquí hay más.
	public static final StreamCodec<RegistryFriendlyByteBuf, PlayAnimationPayload> STREAM_CODEC =
			CustomPacketPayload.codec(PlayAnimationPayload::write, PlayAnimationPayload::read);

	private static PlayAnimationPayload read(RegistryFriendlyByteBuf buf) {
		return new PlayAnimationPayload(buf.readUUID(), buf.readResourceLocation(), buf.readVarInt(),
				buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(),
				buf.readOptional(b -> new Vec3(b.readFloat(), b.readFloat(), b.readFloat())));
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeUUID(playerId);
		buf.writeResourceLocation(animation);
		buf.writeVarInt(startTick);
		buf.writeVarInt(keyTick);
		buf.writeVarInt(loopFromTick);
		buf.writeBoolean(holdAtKey);
		buf.writeVarInt(expectedHoldTicks);
		buf.writeOptional(activatorPosition, (b, position) -> {
			b.writeFloat((float) position.x);
			b.writeFloat((float) position.y);
			b.writeFloat((float) position.z);
		});
	}

	@Override
	public CustomPacketPayload.Type<PlayAnimationPayload> type() {
		return TYPE;
	}
}
