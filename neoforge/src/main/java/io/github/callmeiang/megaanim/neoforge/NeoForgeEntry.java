package io.github.callmeiang.megaanim.neoforge;

import io.github.callmeiang.megaanim.MegaAnimMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/** Punto de entrada común (servidor y cliente) en NeoForge. */
@Mod(MegaAnimMod.MOD_ID)
public final class NeoForgeEntry {

	public NeoForgeEntry(IEventBus modBus, ModContainer mod) {
		MegaAnimMod.initialize(new NeoForgePlatform(modBus, mod));
	}
}
