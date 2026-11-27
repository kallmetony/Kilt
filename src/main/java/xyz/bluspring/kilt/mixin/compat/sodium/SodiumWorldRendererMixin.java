package xyz.bluspring.kilt.mixin.compat.sodium;

import com.mojang.blaze3d.vertex.PoseStack;
import com.moulberry.mixinconstraints.annotations.IfModLoaded;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import xyz.bluspring.kilt.injections.client.renderer.LevelRendererInjection;
import xyz.bluspring.kilt.mixin.LevelRendererAccessor;

// Kilt: Sodium only calls renderLayer for solid (twice, solid + cutout) and translucent, so injecting there
// never fired the cutout_mipped/cutout/tripwire stages and fired AFTER_SOLID twice, before drawing.
// drawChunkLayer is called once per vanilla chunk layer, so dispatch at its end (matching Forge's "after" semantics).
@IfModLoaded("sodium")
@Mixin(SodiumWorldRenderer.class)
@Pseudo
public abstract class SodiumWorldRendererMixin {
    @IfModLoaded(value = "sodium", maxVersion = "0.5.8")
    @Dynamic
    @Inject(method = "drawChunkLayer", at = @At("TAIL"), remap = false)
    public void kilt$sodiumDispatchRenderEventBasedOnType(RenderType renderLayer, PoseStack matrixStack, double x, double y, double z, CallbackInfo ci) {
        var stage = RenderLevelStageEvent.Stage.fromRenderType(renderLayer);

        if (stage != null) {
            var mc = Minecraft.getInstance();
            var levelRenderer = (LevelRendererAccessor) mc.levelRenderer;
            var projectionMatrix = ((LevelRendererInjection) mc.levelRenderer).kilt$getProjectionMatrix();

            // it might be possible for this to be null, so let's just make sure that never happens.
            if (projectionMatrix == null)
                return;

            MinecraftForge.EVENT_BUS.post(new RenderLevelStageEvent(stage, mc.levelRenderer, matrixStack, projectionMatrix, levelRenderer.getTicks(), mc.getPartialTick(), mc.gameRenderer.getMainCamera(), levelRenderer.getCapturedFrustum() != null ? levelRenderer.getCapturedFrustum() : levelRenderer.getCullingFrustum()));
        }
    }

    @IfModLoaded(value = "sodium", minVersion = "0.5.9")
    @Dynamic
    @Inject(method = "drawChunkLayer", at = @At("TAIL"), remap = false)
    public void kilt$sodiumDispatchRenderEventBasedOnType(RenderType renderLayer, ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
        var stage = RenderLevelStageEvent.Stage.fromRenderType(renderLayer);

        if (stage != null) {
            var mc = Minecraft.getInstance();
            var levelRenderer = (LevelRendererAccessor) mc.levelRenderer;
            var projectionMatrix = new Matrix4f(matrices.projection());
            var poseStack = new PoseStack();
            poseStack.mulPoseMatrix(new Matrix4f(matrices.modelView()));

            MinecraftForge.EVENT_BUS.post(new RenderLevelStageEvent(stage, mc.levelRenderer, poseStack, projectionMatrix, levelRenderer.getTicks(), mc.getPartialTick(), mc.gameRenderer.getMainCamera(), levelRenderer.getCapturedFrustum() != null ? levelRenderer.getCapturedFrustum() : levelRenderer.getCullingFrustum()));
        }
    }
}
