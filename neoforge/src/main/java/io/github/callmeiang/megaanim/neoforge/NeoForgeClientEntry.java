package io.github.callmeiang.megaanim.neoforge;

import io.github.callmeiang.megaanim.MegaAnimMod;
import io.github.callmeiang.megaanim.client.ClientSettings;
import io.github.callmeiang.megaanim.client.MegaAnimClient;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Punto de entrada del cliente en NeoForge. Se crea después de {@link NeoForgeEntry}. */
@Mod(value = MegaAnimMod.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {

	public NeoForgeClientEntry(IEventBus modBus, ModContainer mod) {
		// En las pruebas de datos de NeoForge no hay cliente de verdad.
		if (Minecraft.getInstance() == null) {
			return;
		}
		MegaAnimClient.initialize(new NeoForgeClientPlatform(modBus));
		// El botón de ajustes de la lista de mods.
		mod.registerExtensionPoint(IConfigScreenFactory.class,
				(container, parent) -> ClientSettings.createScreen(parent).orElse(parent));
	}
}
