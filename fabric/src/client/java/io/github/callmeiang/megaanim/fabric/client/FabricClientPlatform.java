package io.github.callmeiang.megaanim.fabric.client;

import io.github.callmeiang.megaanim.client.platform.ClientPlatform;
import io.github.callmeiang.megaanim.client.platform.WorldFrame;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;
import java.util.function.Function;

/** {@link ClientPlatform} con Fabric API. */
final class FabricClientPlatform extends ClientPlatform {

	@Override
	public <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
		ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload));
	}

	@Override
	public boolean canSend(CustomPacketPayload.Type<?> type) {
		return ClientPlayNetworking.canSend(type);
	}

	@Override
	public void send(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	@Override
	public void onTickEnd(Consumer<Minecraft> listener) {
		ClientTickEvents.END_CLIENT_TICK.register(listener::accept);
	}

	@Override
	public void onJoin(Runnable listener) {
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(listener));
	}

	@Override
	public void onDisconnect(Runnable listener) {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(listener));
	}

	@Override
	public void onRenderWorld(Consumer<WorldFrame> listener) {
		WorldRenderEvents.AFTER_ENTITIES.register(context -> {
			if (context.matrixStack() != null && context.consumers() != null) {
				listener.accept(new WorldFrame(context.matrixStack(), context.consumers(),
						context.tickCounter().getGameTimeDeltaPartialTick(false), context.camera().getPosition(), context.world()));
			}
		});
	}

	@Override
	public void registerKey(KeyMapping key) {
		KeyBindingHelper.registerKeyBinding(key);
	}

	@Override
	public void registerCommands(Commands commands) {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> commands.register(dispatcher));
	}

	@Override
	public void registerParticle(ResourceLocation id, SimpleParticleType type,
								 Function<SpriteSet, ParticleProvider<SimpleParticleType>> provider) {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, type);
		ParticleFactoryRegistry.getInstance().register(type, provider::apply);
	}
}
