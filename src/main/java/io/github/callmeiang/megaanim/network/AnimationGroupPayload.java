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
 * Paquete servidor → cliente: de qué apartado del menú es la animación del {@link PlayAnimationPayload} que viene justo
 * después. Va aparte para no cambiar ese paquete: así las versiones anteriores del mod siguen siendo compatibles.
 *
 * @param playerId jugador que se anima
 * @param group    id de {@link io.github.callmeiang.megaanim.selector.AnimationGroup}
 */
public record AnimationGroupPayload(UUID playerId, String group) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<AnimationGroupPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "animation_group"));

	public static final StreamCodec<RegistryFriendlyByteBuf, AnimationGroupPayload> STREAM_CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, AnimationGroupPayload::playerId,
			ByteBufCodecs.STRING_UTF8, AnimationGroupPayload::group,
			AnimationGroupPayload::new);

	@Override
	public CustomPacketPayload.Type<AnimationGroupPayload> type() {
		return TYPE;
	}
}
