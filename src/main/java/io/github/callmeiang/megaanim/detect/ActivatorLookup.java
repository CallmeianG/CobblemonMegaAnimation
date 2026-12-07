package io.github.callmeiang.megaanim.detect;

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Busca el activador de mega que lleva equipado un jugador.
 *
 * <p>Solo usa Accessories y los tags de Mega Showdown (los mismos que MSD comprueba para
 * permitir megaevolucionar). No usa ninguna clase interna de MSD.</p>
 */
public final class ActivatorLookup {

	private static final TagKey<Item> MEGA_BRACELET = tag("mega_bracelet");
	private static final TagKey<Item> OMNI_RING = tag("omni_ring");

	private ActivatorLookup() {
	}

	private static TagKey<Item> tag(String path) {
		return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("mega_showdown", path));
	}

	/** @return el activador equipado, o {@link ItemStack#EMPTY} si no hay ninguno */
	public static ItemStack findMegaActivator(ServerPlayer player) {
		AccessoriesCapability capability = AccessoriesCapability.get(player);
		if (capability == null) {
			return ItemStack.EMPTY;
		}
		SlotEntryReference found = capability.getFirstEquipped(
				stack -> stack.is(MEGA_BRACELET) || stack.is(OMNI_RING));
		return found == null ? ItemStack.EMPTY : found.stack();
	}
}
