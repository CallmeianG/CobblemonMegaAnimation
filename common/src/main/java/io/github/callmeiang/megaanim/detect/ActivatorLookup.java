package io.github.callmeiang.megaanim.detect;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Busca el activador de mega que lleva equipado un jugador.
 *
 * <p>Solo usa Accessories y los tags de Mega Showdown (los mismos que MSD comprueba para
 * permitir megaevolucionar). No usa ninguna clase interna de MSD.</p>
 */
public final class ActivatorLookup {

	private static final TagKey<Item> MEGA_BRACELET = tag("mega_bracelet");
	private static final TagKey<Item> OMNI_RING = tag("omni_ring");
	private static final TagKey<Item> TERA_ORB = tag("tera_orb");
	private static final TagKey<Item> DYNAMAX_BAND = tag("dynamax_band");
	private static final TagKey<Item> Z_RING = tag("z_ring");

	private ActivatorLookup() {
	}

	private static TagKey<Item> tag(String path) {
		return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("mega_showdown", path));
	}

	/** @return el activador de mega equipado, o {@link ItemStack#EMPTY} si no hay ninguno */
	public static ItemStack findMegaActivator(ServerPlayer player) {
		return findEquipped(player, stack -> stack.is(MEGA_BRACELET) || stack.is(OMNI_RING));
	}

	/** @return la Teraesfera equipada (u otro activador de tera), o {@link ItemStack#EMPTY} si no hay ninguno */
	public static ItemStack findTeraActivator(ServerPlayer player) {
		return findEquipped(player, stack -> stack.is(TERA_ORB) || stack.is(OMNI_RING));
	}

	/** @return la Maximuñequera equipada (u otro activador de Dinamax), o {@link ItemStack#EMPTY} si no hay ninguno */
	public static ItemStack findDynamaxActivator(ServerPlayer player) {
		return findEquipped(player, stack -> stack.is(DYNAMAX_BAND) || stack.is(OMNI_RING));
	}

	/** @return el Aro Z equipado (u otro activador de movimientos Z), o {@link ItemStack#EMPTY} si no hay ninguno */
	public static ItemStack findZActivator(ServerPlayer player) {
		return findEquipped(player, stack -> stack.is(Z_RING) || stack.is(OMNI_RING));
	}

	private static ItemStack findEquipped(ServerPlayer player, Predicate<ItemStack> activator) {
		AccessoriesCapability capability = AccessoriesCapability.get(player);
		if (capability == null) {
			return ItemStack.EMPTY;
		}
		SlotEntryReference found = capability.getFirstEquipped(activator);
		return found == null ? ItemStack.EMPTY : found.stack();
	}
}
