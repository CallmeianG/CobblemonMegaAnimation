package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.battleend.CustomAnimationFile;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Paquete cliente → servidor: qué animación quiere el jugador al ganar o al perder contra otro.
 *
 * @param outcome       id de {@link io.github.callmeiang.megaanim.battleend.Outcome}
 * @param choice        nombre de la animación, o {@code random}, {@code none} o {@code custom}
 * @param file          con {@code custom}, su archivo ({@link CustomAnimationFile}); si no, vacío
 * @param durationTicks con {@code custom}, lo que dura
 */
public record BattleEndChoicePayload(String outcome, String choice, byte[] file, int durationTicks) implements CustomPacketPayload {

	private static final int MAX_NAME = 64;

	public static final CustomPacketPayload.Type<BattleEndChoicePayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "battle_end_choice"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BattleEndChoicePayload> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(MAX_NAME), BattleEndChoicePayload::outcome,
			ByteBufCodecs.stringUtf8(MAX_NAME), BattleEndChoicePayload::choice,
			ByteBufCodecs.byteArray(CustomAnimationFile.MAX_PACKED_BYTES), BattleEndChoicePayload::file,
			ByteBufCodecs.VAR_INT, BattleEndChoicePayload::durationTicks,
			BattleEndChoicePayload::new);

	@Override
	public CustomPacketPayload.Type<BattleEndChoicePayload> type() {
		return TYPE;
	}
}
