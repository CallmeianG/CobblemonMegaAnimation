package io.github.callmeiang.megaanim.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.Codec;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.platform.Platform;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** {@link Platform} con Fabric API. */
final class FabricPlatform extends Platform {

	private static final AttachmentType<Map<ResourceLocation, Integer>> LAST_ROLLS = AttachmentRegistry.create(
			ResourceLocation.fromNamespaceAndPath(MegaAnimMod.MOD_ID, "last_rolls"),
			builder -> builder.persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT)).copyOnDeath());

	private static ModContainer mod() {
		return FabricLoader.getInstance().getModContainer(MegaAnimMod.MOD_ID).orElseThrow();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public String modVersion() {
		return mod().getMetadata().getVersion().getFriendlyString();
	}

	@Override
	public Path configFolder() {
		return FabricLoader.getInstance().getConfigDir();
	}

	@Override
	public Optional<Path> findResource(String path) {
		return mod().findPath(path);
	}

	@Override
	public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
															StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		PayloadTypeRegistry.playS2C().register(type, codec);
	}

	@Override
	public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
															StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		PayloadTypeRegistry.playC2S().register(type, codec);
	}

	@Override
	public <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, BiConsumer<T, ServerPlayer> handler) {
		ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context.player()));
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return ServerPlayNetworking.canSend(player, type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	@Override
	public Collection<ServerPlayer> tracking(Entity entity) {
		return PlayerLookup.tracking(entity);
	}

	@Override
	public void onServerStarted(Consumer<MinecraftServer> listener) {
		ServerLifecycleEvents.SERVER_STARTED.register(listener::accept);
	}

	@Override
	public void onServerStopped(Consumer<MinecraftServer> listener) {
		ServerLifecycleEvents.SERVER_STOPPED.register(listener::accept);
	}

	@Override
	public void onServerTickEnd(Consumer<MinecraftServer> listener) {
		ServerTickEvents.END_SERVER_TICK.register(listener::accept);
	}

	@Override
	public void onJoin(Consumer<ServerPlayer> listener) {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> listener.accept(handler.player));
	}

	@Override
	public void onLeave(Consumer<ServerPlayer> listener) {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> listener.accept(handler.player));
	}

	@Override
	public void onStartTracking(BiConsumer<Entity, ServerPlayer> listener) {
		EntityTrackingEvents.START_TRACKING.register(listener::accept);
	}

	@Override
	public void onRegisterCommands(Consumer<CommandDispatcher<CommandSourceStack>> listener) {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> listener.accept(dispatcher));
	}

	@Override
	public void registerDataLoader(ResourceLocation id, ResourceManagerReloadListener loader) {
		ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
			@Override
			public ResourceLocation getFabricId() {
				return id;
			}

			@Override
			public void onResourceManagerReload(ResourceManager manager) {
				loader.onResourceManagerReload(manager);
			}
		});
	}

	@Override
	public GameRules.Key<GameRules.BooleanValue> registerGameRule(String name, GameRules.Category category, boolean byDefault) {
		return GameRuleRegistry.register(name, category, GameRuleFactory.createBooleanRule(byDefault));
	}

	@Override
	public Map<ResourceLocation, Integer> lastRolls(ServerPlayer player) {
		return player.getAttachedOrElse(LAST_ROLLS, Map.of());
	}

	@Override
	public void saveLastRolls(ServerPlayer player, Map<ResourceLocation, Integer> rolls) {
		player.setAttached(LAST_ROLLS, rolls);
	}
}
