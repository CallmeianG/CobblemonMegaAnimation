package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/**
 * Tipo de cada cristal Z de Mega Showdown, por su id: da el baile y el color de los efectos. No usa ninguna clase de MSD.
 *
 * <p>Un cristal que no esté aquí (de otro mod, o nuevo) usa el tipo principal del Pokémon.</p>
 */
public final class ZCrystalTypes {

	private static final Map<String, String> TYPES = Map.ofEntries(
			// Uno por tipo.
			Map.entry("normalium_z", "normal"), Map.entry("firium_z", "fire"), Map.entry("waterium_z", "water"),
			Map.entry("electrium_z", "electric"), Map.entry("grassium_z", "grass"), Map.entry("icium_z", "ice"),
			Map.entry("fightinium_z", "fighting"), Map.entry("poisonium_z", "poison"), Map.entry("groundium_z", "ground"),
			Map.entry("flyinium_z", "flying"), Map.entry("psychium_z", "psychic"), Map.entry("buginium_z", "bug"),
			Map.entry("rockium_z", "rock"), Map.entry("ghostium_z", "ghost"), Map.entry("dragonium_z", "dragon"),
			Map.entry("darkinium_z", "dark"), Map.entry("steelium_z", "steel"), Map.entry("fairium_z", "fairy"),
			// Los de un solo Pokémon: el tipo de su movimiento.
			Map.entry("pikanium_z", "electric"), Map.entry("pikashunium_z", "electric"), Map.entry("aloraichium_z", "electric"),
			Map.entry("eevium_z", "normal"), Map.entry("snorlium_z", "normal"), Map.entry("mewnium_z", "psychic"),
			Map.entry("ultranecrozium_z", "psychic"), Map.entry("decidium_z", "ghost"), Map.entry("marshadium_z", "ghost"),
			Map.entry("lunalium_z", "ghost"), Map.entry("incinium_z", "dark"), Map.entry("primarium_z", "water"),
			Map.entry("tapunium_z", "fairy"), Map.entry("mimikium_z", "fairy"), Map.entry("lycanium_z", "rock"),
			Map.entry("kommonium_z", "dragon"), Map.entry("solganium_z", "steel"));

	private ZCrystalTypes() {
	}

	/** @return el tipo del cristal que lleva el Pokémon, en minúsculas (p. ej. {@code "fire"}) */
	static String of(Pokemon pokemon) {
		ResourceLocation item = crystal(pokemon);
		String type = item.getNamespace().equals("mega_showdown") ? TYPES.get(item.getPath()) : null;
		return type != null ? type : pokemon.getPrimaryType().showdownId();
	}

	/** @return el id del ítem que lleva el Pokémon: en un movimiento Z, el cristal */
	static ResourceLocation crystal(Pokemon pokemon) {
		return BuiltInRegistries.ITEM.getKey(pokemon.heldItem().getItem());
	}

	/** Para {@code /megaanim test}: el tipo de una animación del mod, que acaba en el tipo o en el nombre del cristal. */
	public static String ofAnimation(ResourceLocation animation) {
		String name = animation.getPath().replaceFirst("^(omni_ring_)?z_", "");
		return TYPES.getOrDefault(name + "_z", TYPES.containsValue(name) ? name : "electric");
	}
}
