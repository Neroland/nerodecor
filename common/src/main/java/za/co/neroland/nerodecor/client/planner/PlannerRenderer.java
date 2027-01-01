package za.co.neroland.nerodecor.client.planner;

import com.mojang.blaze3d.vertex.PoseStack;

//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
//?} else {
/*import net.minecraft.client.renderer.MultiBufferSource;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerolandcore.client.hologram.HologramRenderer;
import za.co.neroland.nerolandcore.client.hologram.HologramStyle;

/** Draws what {@link PlannerGhost} worked out. Called from the level renderer each frame ({@code LevelRendererMixin}). */
public final class PlannerRenderer {

    private static final HologramStyle STYLE = HologramStyle.steady(0xD0FFFFFF);

    private PlannerRenderer() {
    }

    //? if >=1.21.9 {
    public static void submit(LevelRenderState state, SubmitNodeCollector collector) {
        if (PlannerGhost.mesh().isEmpty() || state.cameraRenderState == null || state.cameraRenderState.pos == null) {
            return;
        }
        PoseStack pose = new PoseStack();
        place(pose, state.cameraRenderState.pos);
        HologramRenderer.submit(PlannerGhost.mesh(), STYLE, HologramRenderer.PLAIN, pose, collector);
    }
    //?} else {
    /*public static void render(PoseStack pose, MultiBufferSource buffers, net.minecraft.client.Camera camera) {
        if (PlannerGhost.mesh().isEmpty()) {
            return;
        }
        pose.pushPose();
        place(pose, camera.getPosition());
        HologramRenderer.submit(PlannerGhost.mesh(), STYLE, HologramRenderer.PLAIN, pose, buffers);
        pose.popPose();
    }
    *///?}

    private static void place(PoseStack pose, Vec3 camera) {
        BlockPos at = PlannerGhost.origin();
        pose.translate(at.getX() - camera.x, at.getY() - camera.y, at.getZ() - camera.z);
    }
}
