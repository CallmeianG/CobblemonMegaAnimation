package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Paquete servidor → cliente: archivo de la animación personalizada que pide el {@link PlayAnimationPayload} que viene
 * justo después.
 *
 * @param animation id con el que se va a pedir ({@link CustomAnimationFile#id})
 * @param file      el archivo ({@link CustomAnimationFile})
 */
public record CustomAnimationPayload(ResourceLocation animation, byte[] file) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<CustomAnimationPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "custom_animation"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CustomAnimationPayload> STREAM_CODEC = StreamCodec.composite(
			ResourceLocation.STREAM_CODEC, CustomAnimationPayload::animation,
			ByteBufCodecs.byteArray(CustomAnimationFile.MAX_PACKED_BYTES), CustomAnimationPayload::file,
			CustomAnimationPayload::new);

	@Override
	public CustomPacketPayload.Type<CustomAnimationPayload> type() {
		return TYPE;
	}
}
