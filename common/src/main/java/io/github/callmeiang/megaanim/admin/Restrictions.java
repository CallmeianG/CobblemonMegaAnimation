package io.github.callmeiang.megaanim.admin;

import com.mojang.authlib.GameProfile;
import io.github.callmeiang.megaanim.selector.AnimationGroup;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lo que los operadores no dejan usar a cada jugador ({@code /megaadmin restringir}). Se guarda con el mundo, en
 * {@code data/megaanim_restrictions.dat}, así que dura aunque el jugador salga o el servidor se reinicie.
 *
 * <ul>
 *   <li><b>Animaciones:</b> ni las hace ni ve las de los demás. Lo impide el servidor.</li>
 *   <li><b>Cámara y efectos:</b> no los ve. Lo aplica su cliente, que recibe la lista al entrar.</li>
 * </ul>
 *
 * <p>Restringir una opción en general se guarda como restringirla en todos los apartados: así luego se puede permitir
 * solo uno.</p>
 */
public final class Restrictions extends SavedData {

	private static final String FILE = "megaanim_restrictions";
	private static final String PLAYERS = "players";
	private static final String ID = "id";
	private static final String NAME = "name";
	private static final String BLOCKED = "blocked";

	/** @param name el último nombre que se le conoce, para {@code /megaadmin lista} */
	public record Entry(String name, Set<ViewSetting> blocked) {
	}

	private final Map<UUID, Entry> players = new HashMap<>();

	private Restrictions() {
	}

	public static Restrictions of(MinecraftServer server) {
		return server.overworld().getDataStorage()
				.computeIfAbsent(new SavedData.Factory<>(Restrictions::new, Restrictions::load, null), FILE);
	}

	/** @return si ese jugador no puede ver, ni hacer, las animaciones de ese apartado */
	public static boolean blocksAnimations(ServerPlayer player, AnimationGroup group) {
		return ViewSetting.restricts(of(player), ViewOption.ANIMATIONS, group);
	}

	/** @return lo que tiene restringido ahora mismo; nada para el dueño de un mundo abierto en LAN */
	static Set<ViewSetting> of(ServerPlayer player) {
		return isOwner(player.server, player.getGameProfile()) ? Set.of() : of(player.server).of(player.getUUID());
	}

	/** Al dueño del mundo no se le restringe nada: jugando solo no tendría el comando para quitárselo. */
	static boolean isOwner(MinecraftServer server, GameProfile player) {
		return server.isSingleplayerOwner(player);
	}

	public Set<ViewSetting> of(UUID player) {
		Entry entry = players.get(player);
		return entry == null ? Set.of() : entry.blocked();
	}

	/** @return los jugadores con algo restringido */
	public List<Entry> all() {
		return List.copyOf(players.values());
	}

	/**
	 * Restringe o permite unas opciones a un jugador, esté conectado o no.
	 *
	 * @param group apartado, o {@code null} para todos
	 * @return si ha cambiado algo
	 */
	boolean change(GameProfile player, Collection<ViewOption> options, AnimationGroup group, boolean block) {
		Set<ViewSetting> blocked = new HashSet<>(of(player.getId()));
		boolean changed = false;
		for (ViewOption option : options) {
			for (AnimationGroup each : group == null ? List.of(AnimationGroup.values()) : List.of(group)) {
				ViewSetting setting = new ViewSetting(option, each);
				changed |= block ? blocked.add(setting) : blocked.remove(setting);
			}
		}
		if (changed) {
			if (blocked.isEmpty()) {
				players.remove(player.getId());
			} else {
				players.put(player.getId(), new Entry(player.getName(), blocked));
			}
			setDirty();
		}
		return changed;
	}

	private static Restrictions load(CompoundTag tag, HolderLookup.Provider registries) {
		Restrictions loaded = new Restrictions();
		for (Tag each : tag.getList(PLAYERS, Tag.TAG_COMPOUND)) {
			CompoundTag player = (CompoundTag) each;
			List<String> blocked = new ArrayList<>();
			player.getList(BLOCKED, Tag.TAG_STRING).forEach(id -> blocked.add(id.getAsString()));
			loaded.players.put(player.getUUID(ID), new Entry(player.getString(NAME), ViewSetting.parse(blocked)));
		}
		return loaded;
	}

	@Override
	public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		players.forEach((id, entry) -> {
			CompoundTag player = new CompoundTag();
			player.putUUID(ID, id);
			player.putString(NAME, entry.name());
			ListTag blocked = new ListTag();
			entry.blocked().stream().map(ViewSetting::id).sorted().forEach(setting -> blocked.add(StringTag.valueOf(setting)));
			player.put(BLOCKED, blocked);
			list.add(player);
		});
		tag.put(PLAYERS, list);
		return tag;
	}
}
