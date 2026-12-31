package io.github.callmeiang.megaanim.detect;

import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Datos de una Mega Evolución detectada.
 *
 * @param player    jugador dueño del Pokémon
 * @param pokemon   Pokémon que megaevoluciona
 * @param activator activador equipado, o {@link ItemStack#EMPTY} si no se encontró
 * @param inBattle  {@code true} si ocurrió dentro de una batalla
 */
public record MegaEvolutionContext(ServerPlayer player, Pokemon pokemon, ItemStack activator, boolean inBattle) {
}
