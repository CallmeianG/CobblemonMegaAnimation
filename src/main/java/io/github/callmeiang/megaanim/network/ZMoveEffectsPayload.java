package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Paquete servidor → cliente: datos del movimiento Z para los efectos de la animación que acaba de empezar. Va justo
 * después de su {@link PlayAnimationPayload}.
 *
 * @param playerId        jugador que se anima
 * @param crystalType     tipo del cristal Z (p. ej. {@code "fire"}): da el color
 * @param pokemonEntityId entidad a la que se lanza la Z, o {@link #NO_POKEMON}
 */
public record ZMoveEffectsPayload(UUID playerId, String crystalType, int pokemonEntityId) implements CustomPacketPayload {

	public static final int NO_POKEMON = -1;

	public static final CustomPacketPayload.Type<ZMoveEffectsPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "z_move_effects"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ZMoveEffectsPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, ZMoveEffectsPayload::playerId,
			ByteBufCodecs.STRING_UTF8, ZMoveEffectsPayload::crystalType,
			ByteBufCodecs.INT, ZMoveEffectsPayload::pokemonEntityId,
			ZMoveEffectsPayload::new);

	@Override
	public CustomPacketPayload.Type<ZMoveEffectsPayload> type() {
		return TYPE;
	}
}
