package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/** Paquete servidor → cliente: todo lo que este jugador tiene restringido, al entrar y cada vez que cambia. */
public record RestrictionsPayload(Set<ViewSetting> blocked) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<RestrictionsPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "restrictions"));

	public static final StreamCodec<RegistryFriendlyByteBuf, RestrictionsPayload> STREAM_CODEC = StreamCodec.composite(
			ViewSetting.SET_CODEC, RestrictionsPayload::blocked,
			RestrictionsPayload::new);

	@Override
	public CustomPacketPayload.Type<RestrictionsPayload> type() {
		return TYPE;
	}
}
