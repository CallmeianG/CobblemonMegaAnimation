package io.github.callmeiang.megaanim.platform;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Lo que el mod necesita del cargador (Fabric o NeoForge) en los dos lados. Es la <b>única</b> puerta del código común a
 * él: cada cargador la implementa en su módulo, junto a su punto de entrada.
 *
 * <p>Lo exclusivo del cliente está en {@code ClientPlatform}.</p>
 */
public abstract class Platform {

	private static Platform current;

	/** Lo llama el punto de entrada, antes que nada. */
	public static void use(Platform platform) {
		current = platform;
	}

	public static Platform get() {
		return current;
	}

	public abstract boolean isModLoaded(String modId);

	/** @return la versión de este mod */
	public abstract String modVersion();

	public abstract Path configFolder();

	/** @return un archivo o carpeta del jar de este mod, si existe */
	public abstract Optional<Path> findResource(String path);

	// ---- Red. Quien no tenga el mod puede entrar igual: a ese no se le manda nada.

	/** Declara un paquete servidor → cliente. */
	public abstract <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
																	 StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

	/** Declara un paquete cliente → servidor; {@link #receive} dice qué hacer con él. */
	public abstract <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
																	 StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

	public abstract <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type, BiConsumer<T, ServerPlayer> handler);

	public abstract boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

	public abstract void send(ServerPlayer player, CustomPacketPayload payload);

	/** @return quienes ven a esa entidad; si es un jugador, puede no incluirlo */
	public abstract Collection<ServerPlayer> tracking(Entity entity);

	// ---- Avisos del servidor

	public abstract void onServerStarted(Consumer<MinecraftServer> listener);

	public abstract void onServerStopped(Consumer<MinecraftServer> listener);

	public abstract void onServerTickEnd(Consumer<MinecraftServer> listener);

	public abstract void onJoin(Consumer<ServerPlayer> listener);

	public abstract void onLeave(Consumer<ServerPlayer> listener);

	/** Un jugador empieza a ver a una entidad. En ese momento, su cliente puede no tenerla todavía. */
	public abstract void onStartTracking(BiConsumer<Entity, ServerPlayer> listener);

	public abstract void onRegisterCommands(Consumer<CommandDispatcher<CommandSourceStack>> listener);

	// ---- Registros

	/** Se vuelve a cargar con los paquetes de datos. */
	public abstract void registerDataLoader(ResourceLocation id, ResourceManagerReloadListener loader);

	public abstract GameRules.Key<GameRules.BooleanValue> registerGameRule(String name, GameRules.Category category, boolean byDefault);

	/** @return entrada de animación → último número que le salió a este jugador; se guarda con él y dura al morir */
	public abstract Map<ResourceLocation, Integer> lastRolls(ServerPlayer player);

	public abstract void saveLastRolls(ServerPlayer player, Map<ResourceLocation, Integer> rolls);
}
