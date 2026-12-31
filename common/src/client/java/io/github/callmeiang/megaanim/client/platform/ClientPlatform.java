package io.github.callmeiang.megaanim.client.platform;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
import java.util.function.Function;

/** Como {@code Platform}, para lo que solo existe en el cliente. */
public abstract class ClientPlatform {

	private static ClientPlatform current;

	/** Lo llama el punto de entrada del cliente, antes que nada. */
	public static void use(ClientPlatform platform) {
		current = platform;
	}

	public static ClientPlatform get() {
		return current;
	}

	/** Quien registra los comandos del cliente; cada cargador usa su propio tipo de origen. */
	public interface Commands {
		<S extends SharedSuggestionProvider> void register(CommandDispatcher<S> dispatcher);
	}

	/** El paquete tiene que estar declarado con {@code Platform.clientbound}. Se ejecuta en el hilo del cliente. */
	public abstract <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Consumer<T> handler);

	/** @return si el servidor entiende ese paquete; {@code false} si no hay servidor */
	public abstract boolean canSend(CustomPacketPayload.Type<?> type);

	public abstract void send(CustomPacketPayload payload);

	public abstract void onTickEnd(Consumer<Minecraft> listener);

	/** Ya dentro del servidor o del mundo. */
	public abstract void onJoin(Runnable listener);

	public abstract void onDisconnect(Runnable listener);

	/** Al dibujar el mundo, justo después de las entidades. */
	public abstract void onRenderWorld(Consumer<WorldFrame> listener);

	public abstract void registerKey(KeyMapping key);

	public abstract void registerCommands(Commands commands);

	/** Registra una partícula, solo en este cliente, y cómo se dibuja. */
	public abstract void registerParticle(ResourceLocation id, SimpleParticleType type,
										  Function<SpriteSet, ParticleProvider<SimpleParticleType>> provider);
}
