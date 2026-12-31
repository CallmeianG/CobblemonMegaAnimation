package io.github.callmeiang.megaanim.client.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que hace falta para dibujar en el mundo en un fotograma.
 *
 * @param matrices con el origen en la cámara
 * @param camera   posición de la cámara
 */
public record WorldFrame(PoseStack matrices, MultiBufferSource consumers, float partialTick, Vec3 camera, ClientLevel level) {
}
