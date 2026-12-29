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
 * Paquete servidor → cliente: datos del Dinamax para los efectos de la animación que acaba de empezar. Va justo después
 * de su {@link PlayAnimationPayload}.
 *
 * @param playerId        jugador que se anima
 * @param ball            ítem de la Poké Ball del Pokémon: es la que crece
 * @param pokemonEntityId entidad del Pokémon, o {@link #NO_POKEMON}
 */
public record DynamaxEffectsPayload(UUID playerId, ResourceLocation ball, int pokemonEntityId) implements CustomPacketPayload {

	public static final int NO_POKEMON = -1;

	public static final CustomPacketPayload.Type<DynamaxEffectsPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "dynamax_effects"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DynamaxEffectsPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, DynamaxEffectsPayload::playerId,
			ResourceLocation.STREAM_CODEC, DynamaxEffectsPayload::ball,
			ByteBufCodecs.INT, DynamaxEffectsPayload::pokemonEntityId,
			DynamaxEffectsPayload::new);

	@Override
	public CustomPacketPayload.Type<DynamaxEffectsPayload> type() {
		return TYPE;
	}
}
