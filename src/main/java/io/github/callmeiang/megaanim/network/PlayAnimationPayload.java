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
 * Paquete servidor → cliente: "reproduce esta animación sobre este jugador".
 *
 * @param playerId  UUID del jugador que se anima (no tiene por qué ser quien recibe el paquete)
 * @param animation id de la animación, {@code <modid>:<campo "name" del JSON>}
 * @param startTick tick desde el que reproducirla; 0 = desde el principio, mayor si se llega a mitad
 */
public record PlayAnimationPayload(UUID playerId, ResourceLocation animation, int startTick)
		implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<PlayAnimationPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "play_animation"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PlayAnimationPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, PlayAnimationPayload::playerId,
			ResourceLocation.STREAM_CODEC, PlayAnimationPayload::animation,
			ByteBufCodecs.VAR_INT, PlayAnimationPayload::startTick,
			PlayAnimationPayload::new);

	@Override
	public CustomPacketPayload.Type<PlayAnimationPayload> type() {
		return TYPE;
	}
}
