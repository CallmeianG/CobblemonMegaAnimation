package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Paquete servidor → cliente: corta la animación de este jugador, porque se movió o le hicieron daño, y le devuelve la
 * cámara.
 *
 * @param playerId UUID del jugador que se estaba animando
 */
public record StopAnimationPayload(UUID playerId) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<StopAnimationPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "stop_animation"));

	public static final StreamCodec<RegistryFriendlyByteBuf, StopAnimationPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, StopAnimationPayload::playerId,
			StopAnimationPayload::new);

	@Override
	public CustomPacketPayload.Type<StopAnimationPayload> type() {
		return TYPE;
	}
}
