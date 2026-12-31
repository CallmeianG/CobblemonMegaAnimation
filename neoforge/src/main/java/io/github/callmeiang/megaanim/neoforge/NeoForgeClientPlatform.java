package io.github.callmeiang.megaanim.neoforge;

import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.client.platform.WorldFrame;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.function.Consumer;
import java.util.function.Function;

/** {@link ClientPlatform} con NeoForge. */
final class NeoForgeClientPlatform extends ClientPlatform {

	private final IEventBus modBus;

	NeoForgeClientPlatform(IEventBus modBus) {
		this.modBus = modBus;
	}

	@Override
	@SuppressWarnings("unchecked") // el tipo del paquete es el de su clave
	public <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
		NeoForgePlatform.CLIENT_HANDLERS.put(type, (Consumer<CustomPacketPayload>) (Consumer<?>) handler);
	}

	@Override
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		return connection != null && connection.hasChannel(type);
	}

	@Override
	public void send(CustomPacketPayload payload) {
		PacketDistributor.sendToServer(payload);
	}

	@Override
	public void onTickEnd(Consumer<Minecraft> listener) {
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> listener.accept(Minecraft.getInstance()));
	}

	@Override
	public void onJoin(Runnable listener) {
		// Más tarde, como en Fabric: el aviso llega mientras aún se prepara el mundo.
		NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> Minecraft.getInstance().execute(listener));
	}

	@Override
	public void onDisconnect(Runnable listener) {
		NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> Minecraft.getInstance().execute(listener));
	}

	@Override
	public void onRenderWorld(Consumer<WorldFrame> listener) {
		NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, event -> {
			Minecraft client = Minecraft.getInstance();
			if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && client.level != null) {
				listener.accept(new WorldFrame(event.getPoseStack(), client.renderBuffers().bufferSource(),
						event.getPartialTick().getGameTimeDeltaPartialTick(false), event.getCamera().getPosition(), client.level));
			}
		});
	}

	@Override
	public void registerKey(KeyMapping key) {
		modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(key));
	}

	@Override
	public void registerCommands(Commands commands) {
		NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event -> commands.register(event.getDispatcher()));
	}

	@Override
	public void registerParticle(ResourceLocation id, SimpleParticleType type,
								 Function<SpriteSet, ParticleProvider<SimpleParticleType>> provider) {
		modBus.addListener(RegisterEvent.class, event -> event.register(Registries.PARTICLE_TYPE, id, () -> type));
		modBus.addListener(RegisterParticleProvidersEvent.class, event -> event.registerSpriteSet(type, provider::apply));
	}
}
