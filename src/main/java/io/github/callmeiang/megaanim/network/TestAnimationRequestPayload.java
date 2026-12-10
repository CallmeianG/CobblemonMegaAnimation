package io.github.callmeiang.megaanim.network;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Paquete cliente → servidor: "lanza una animación de prueba sobre mí" ({@code /megaanim test [animación]}).
 * El servidor comprueba que quien lo pide es operador.
 *
 * @param animation la animación indicada, o vacío para la que corresponde al activador equipado
 */
public record TestAnimationRequestPayload(Optional<ResourceLocation> animation) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<TestAnimationRequestPayload> TYPE = new CustomPacketPayload.Type<>(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "test_animation"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TestAnimationRequestPayload> STREAM_CODEC =
			CustomPacketPayload.codec(TestAnimationRequestPayload::write, TestAnimationRequestPayload::read);

	private static TestAnimationRequestPayload read(RegistryFriendlyByteBuf buf) {
		return new TestAnimationRequestPayload(buf.readOptional(ResourceLocation.STREAM_CODEC));
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeOptional(animation, ResourceLocation.STREAM_CODEC);
	}

	@Override
	public CustomPacketPayload.Type<TestAnimationRequestPayload> type() {
		return TYPE;
	}
}
