package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.admin.ViewSetting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

/**
 * Paquete cliente → servidor: qué tiene apagado este jugador.
 *
 * @param version versión del mod en su cliente
 */
public record SettingsReportPayload(String version, Set<ViewSetting> off) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<SettingsReportPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "settings_report"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SettingsReportPayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(64), SettingsReportPayload::version,
			ViewSetting.SET_CODEC, SettingsReportPayload::off,
			SettingsReportPayload::new);

	@Override
	public CustomPacketPayload.Type<SettingsReportPayload> type() {
		return TYPE;
	}
}
