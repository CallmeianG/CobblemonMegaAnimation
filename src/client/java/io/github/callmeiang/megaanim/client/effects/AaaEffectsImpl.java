package io.github.callmeiang.megaanim.client.effects;

import mod.chloeprime.aaaparticles.api.client.EffectRegistry;
import mod.chloeprime.aaaparticles.api.common.AAALevel;
import mod.chloeprime.aaaparticles.api.common.ParticleEmitterInfo;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Única clase que usa AAA Particles (API pública, verificada en su código fuente 2.2.3 para Fabric 1.21.1). Solo se
 * carga si el mod está instalado: se llega a ella a través de {@link AaaEffects}.
 */
final class AaaEffectsImpl {

	private AaaEffectsImpl() {
	}

	static boolean play(ClientLevel level, ResourceLocation effect, Vec3 position, float scale) {
		// Sin archivo .efkefc para ese id no hay nada que lanzar (AAA Particles lo registra al cargar los recursos).
		if (EffectRegistry.get(effect) == null) {
			return false;
		}
		// En el cliente, create() da un emisor local y addParticle lo reproduce aquí mismo, sin paquetes.
		ParticleEmitterInfo info = ParticleEmitterInfo.create(level, effect).position(position).scale(scale);
		AAALevel.addParticle(level, info);
		return true;
	}
}
