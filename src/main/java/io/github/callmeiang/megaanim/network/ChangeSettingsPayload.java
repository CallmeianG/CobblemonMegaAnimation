package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/** Paquete servidor → cliente: un operador enciende o apaga estos ajustes del jugador, como si lo hiciera él en su menú. */
public record ChangeSettingsPayload(Set<ViewSetting> settings, boolean enabled) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<ChangeSettingsPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "change_settings"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ChangeSettingsPayload> STREAM_CODEC = StreamCodec.composite(
			ViewSetting.SET_CODEC, ChangeSettingsPayload::settings,
			ByteBufCodecs.BOOL, ChangeSettingsPayload::enabled,
			ChangeSettingsPayload::new);

	@Override
	public CustomPacketPayload.Type<ChangeSettingsPayload> type() {
		return TYPE;
	}
}
