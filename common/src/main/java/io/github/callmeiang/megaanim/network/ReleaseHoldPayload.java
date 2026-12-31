package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Paquete servidor → cliente: "el Pokémon de este jugador ya se transformó; su animación puede seguir".
 * Suelta la pausa que pidió {@link PlayAnimationPayload#holdAtKey()}.
 *
 * @param playerId UUID del jugador cuya animación estaba en pausa
 */
public record ReleaseHoldPayload(UUID playerId) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<ReleaseHoldPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "release_hold"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ReleaseHoldPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, ReleaseHoldPayload::playerId,
			ReleaseHoldPayload::new);

	@Override
	public CustomPacketPayload.Type<ReleaseHoldPayload> type() {
		return TYPE;
	}
}
