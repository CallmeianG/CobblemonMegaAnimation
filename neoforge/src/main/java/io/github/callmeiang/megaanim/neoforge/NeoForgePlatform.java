package io.github.callmeiang.megaanim.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.serialization.Codec;
import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * {@link Platform} con NeoForge. Los paquetes y los datos del jugador se declaran en su evento de registro, que llega
 * después de iniciar el mod: hasta entonces se apuntan aquí.
 */
final class NeoForgePlatform extends Platform {

	/** Versión del protocolo. Los paquetes son opcionales: quien no tenga el mod puede entrar igual. */
	private static final String PROTOCOL = "1";

	private final ModContainer mod;
	private final List<Consumer<PayloadRegistrar>> payloads = new ArrayList<>();
	private final Map<CustomPacketPayload.Type<?>, BiConsumer<CustomPacketPayload, ServerPlayer>> serverHandlers = new HashMap<>();
	/** Los del cliente los pone {@link NeoForgeClientPlatform}; en un servidor dedicado se queda vacío. */
	static final Map<CustomPacketPayload.Type<?>, Consumer<CustomPacketPayload>> CLIENT_HANDLERS = new HashMap<>();
	private final Supplier<AttachmentType<Map<ResourceLocation, Integer>>> lastRolls;

	NeoForgePlatform(IEventBus modBus, ModContainer mod) {
		this.mod = mod;
		DeferredRegister<AttachmentType<?>> attachments = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MegaAnimMod.MOD_ID);
		lastRolls = attachments.register("last_rolls", () -> AttachmentType.<Map<ResourceLocation, Integer>>builder(() -> Map.of())
				.serialize(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT)).copyOnDeath().build());
		attachments.register(modBus);
		modBus.addListener(RegisterPayloadHandlersEvent.class, event -> {
			PayloadRegistrar registrar = event.registrar(PROTOCOL).optional();
			payloads.forEach(payload -> payload.accept(registrar));
		});
	}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.get().isLoaded(modId);
	}

	@Override
	public String modVersion() {
		return mod.getModInfo().getVersion().toString();
	}

	@Override
	public Path configFolder() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public Optional<Path> findResource(String path) {
		return Optional.of(mod.getModInfo().getOwningFile().getFile().findResource(path)).filter(Files::exists);
	}

	@Override
	public <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
															StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		payloads.add(registrar -> registrar.playToClient(type, codec, (payload, context) -> {
			Consumer<CustomPacketPayload> handler = CLIENT_HANDLERS.get(type);
			if (handler != null) {
				handler.accept(payload);
			}
		}));
	}

	@Override
	public <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
															StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
		payloads.add(registrar -> registrar.playToServer(type, codec, (payload, context) -> {
			BiConsumer<CustomPacketPayload, ServerPlayer> handler = serverHandlers.get(type);
			if (handler != null && context.player() instanceof ServerPlayer player) {
				handler.accept(payload, player);
			}
		}));
	}

	@Override
	@SuppressWarnings("unchecked") // el tipo del paquete es el de su clave
	public <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, BiConsumer<T, ServerPlayer> handler) {
		serverHandlers.put(type, (BiConsumer<CustomPacketPayload, ServerPlayer>) (BiConsumer<?, ServerPlayer>) handler);
	}

	@Override
	public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return player.connection != null && player.connection.hasChannel(type);
	}

	@Override
	public void send(ServerPlayer player, CustomPacketPayload payload) {
		PacketDistributor.sendToPlayer(player, payload);
	}

	@Override
	public Collection<ServerPlayer> tracking(Entity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return List.of();
		}
		ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.get(entity.getId());
		return tracked == null ? List.of() : tracked.seenBy.stream().map(ServerPlayerConnection::getPlayer).toList();
	}

	@Override
	public void onServerStarted(Consumer<MinecraftServer> listener) {
		NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> listener.accept(event.getServer()));
	}

	@Override
	public void onServerStopped(Consumer<MinecraftServer> listener) {
		NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> listener.accept(event.getServer()));
	}

	@Override
	public void onServerTickEnd(Consumer<MinecraftServer> listener) {
		NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> listener.accept(event.getServer()));
	}

	@Override
	public void onJoin(Consumer<ServerPlayer> listener) {
		NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				listener.accept(player);
			}
		});
	}

	@Override
	public void onLeave(Consumer<ServerPlayer> listener) {
		NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				listener.accept(player);
			}
		});
	}

	@Override
	public void onStartTracking(BiConsumer<Entity, ServerPlayer> listener) {
		NeoForge.EVENT_BUS.addListener(PlayerEvent.StartTracking.class, event -> {
			if (event.getEntity() instanceof ServerPlayer viewer) {
				listener.accept(event.getTarget(), viewer);
			}
		});
	}

	@Override
	public void onRegisterCommands(Consumer<CommandDispatcher<CommandSourceStack>> listener) {
		NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> listener.accept(event.getDispatcher()));
	}

	@Override
	public void registerDataLoader(ResourceLocation id, ResourceManagerReloadListener loader) {
		NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, event -> event.addListener(loader));
	}

	@Override
	public GameRules.Key<GameRules.BooleanValue> registerGameRule(String name, GameRules.Category category, boolean byDefault) {
		return GameRules.register(name, category, GameRules.BooleanValue.create(byDefault));
	}

	@Override
	public Map<ResourceLocation, Integer> lastRolls(ServerPlayer player) {
		return player.getExistingData(lastRolls).orElse(Map.of());
	}

	@Override
	public void saveLastRolls(ServerPlayer player, Map<ResourceLocation, Integer> rolls) {
		player.setData(lastRolls, rolls);
	}
}
