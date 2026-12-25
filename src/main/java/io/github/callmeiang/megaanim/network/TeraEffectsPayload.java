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
 * Paquete servidor → cliente: datos de la tera para los efectos de la animación que acaba de empezar. Va justo después
 * de su {@link PlayAnimationPayload}.
 *
 * @param playerId        jugador que se anima
 * @param teraType        teratipo del Pokémon ({@code TeraType.showdownId()}, p. ej. {@code "Water"}): da el color
 * @param pokemonEntityId entidad a la que se lanza la esfera, o {@link #NO_POKEMON}
 */
public record TeraEffectsPayload(UUID playerId, String teraType, int pokemonEntityId) implements CustomPacketPayload {

	public static final int NO_POKEMON = -1;

	public static final CustomPacketPayload.Type<TeraEffectsPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "tera_effects"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TeraEffectsPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, TeraEffectsPayload::playerId,
			ByteBufCodecs.STRING_UTF8, TeraEffectsPayload::teraType,
			ByteBufCodecs.INT, TeraEffectsPayload::pokemonEntityId,
			TeraEffectsPayload::new);

	@Override
	public CustomPacketPayload.Type<TeraEffectsPayload> type() {
		return TYPE;
	}
}
