package za.co.neroland.nerodecor.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?}
//? if <26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
//? if >=1.21.9 <26.2 {
/*import net.minecraft.client.renderer.SubmitNodeStorage;
*///?}

import za.co.neroland.nerodecor.client.planner.PlannerRenderer;

/**
 * Draws the room a Room Planner holds ({@code PlannerRenderer}). One injection on every
 * loader, no loader render event: {@code submitFeatures} on 26.2 and newer, {@code submitBlockEntities} from 1.21.9,
 * {@code renderBlockEntities} from 1.21.2, and the point in {@code renderLevel} where block entities start before that.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    //? if >=26.2 {
    @Inject(method = "submitFeatures(Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Z)V", at = @At("HEAD"))
    private void nerodecor$submitPlanner(LevelRenderState levelRenderState, SubmitNodeCollector submitNodeCollector,
            boolean renderOutline, CallbackInfo ci) {
        PlannerRenderer.submit(levelRenderState, submitNodeCollector);
    }
    //?} else if >=1.21.9 {
    /*@Inject(method = "submitBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/state/level/LevelRenderState;"
            + "Lnet/minecraft/client/renderer/SubmitNodeStorage;)V", at = @At("HEAD"))
    private void nerodecor$submitPlanner(PoseStack poseStack, LevelRenderState levelRenderState,
            SubmitNodeStorage submitNodeStorage, CallbackInfo ci) {
        PlannerRenderer.submit(levelRenderState, submitNodeStorage);
    }
    *///?} else if >=1.21.2 {
    /*// Forge gives the method one more parameter and returns whether anything glows. One
    // injection of the group finds its target on every loader, and the group fails loudly when neither does.
    @org.spongepowered.asm.mixin.injection.Group(name = "nerodecor$planner", min = 1, max = 1)
    @Inject(method = "renderBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/Camera;F)V",
            at = @At("HEAD"), require = 0)
    private void nerodecor$renderPlanner(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource, net.minecraft.client.Camera camera,
            float partialTick, CallbackInfo ci) {
        PlannerRenderer.render(poseStack, bufferSource, camera);
    }

    @org.spongepowered.asm.mixin.injection.Group(name = "nerodecor$planner", min = 1, max = 1)
    @Inject(method = "renderBlockEntities(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/Camera;F"
            + "Lnet/minecraft/client/renderer/culling/Frustum;)Z",
            at = @At("HEAD"), require = 0)
    private void nerodecor$renderPlannerOnForge(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource,
            MultiBufferSource.BufferSource crumblingBufferSource, net.minecraft.client.Camera camera,
            float partialTick, net.minecraft.client.renderer.culling.Frustum frustum,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        PlannerRenderer.render(poseStack, bufferSource, camera);
    }
    *///?} else {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.renderer.RenderBuffers renderBuffers;
    *///?}

    // Before 1.21.2 renderLevel draws everything inline: the room goes in where the block entities start. Separate
    // blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
    //? if >=1.21 <1.21.2 {
    /*@Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerodecor$renderPlanner(net.minecraft.client.DeltaTracker deltaTracker, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        PlannerRenderer.render(new PoseStack(), this.renderBuffers.bufferSource(), camera);
    }
    *///?} else if >=1.20.5 <1.21 {
    /*// 1.20.5 and 1.20.6: the frame's partial tick is a float, the pose a matrix.
    @Inject(method = "renderLevel(FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerodecor$renderPlanner(float partialTick, long finishNanoTime, boolean renderBlockOutline,
            net.minecraft.client.Camera camera, net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f frustumMatrix,
            org.joml.Matrix4f projectionMatrix, CallbackInfo ci) {
        PlannerRenderer.render(new PoseStack(), this.renderBuffers.bufferSource(), camera);
    }
    *///?} else if <1.20.5 {
    /*// 1.20.4 and older: the frame starts from a PoseStack that already holds the camera's rotation.
    @Inject(method = "renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;"
            + "Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;"
            + "Lorg/joml/Matrix4f;)V",
            at = @At(value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=blockentities"))
    private void nerodecor$renderPlanner(PoseStack poseStack, float partialTick, long finishNanoTime,
            boolean renderBlockOutline, net.minecraft.client.Camera camera,
            net.minecraft.client.renderer.GameRenderer gameRenderer,
            net.minecraft.client.renderer.LightTexture lightTexture, org.joml.Matrix4f projectionMatrix,
            CallbackInfo ci) {
        PlannerRenderer.render(poseStack, this.renderBuffers.bufferSource(), camera);
    }
    *///?}
}
