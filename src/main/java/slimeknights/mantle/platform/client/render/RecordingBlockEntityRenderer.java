package slimeknights.mantle.platform.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Block entity renderer that draws using the block entity directly */
public interface RecordingBlockEntityRenderer<T extends BlockEntity> extends BlockEntityRenderer<T,RecordingBlockEntityRenderer.State> {
  /** Draws the block entity */
  void render(T tile, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light, int overlay);

  @Override
  default State createRenderState() {
    return new State();
  }

  @Override
  default void extractRenderState(T tile, State state, float partialTicks, Vec3 cameraPosition, @Nullable CrumblingOverlay breakProgress) {
    BlockEntityRenderer.super.extractRenderState(tile, state, partialTicks, cameraPosition, breakProgress);
    state.recorder.clear();
    render(tile, partialTicks, new PoseStack(), state.recorder, state.lightCoords, OverlayTexture.NO_OVERLAY);
  }

  @Override
  default void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    state.recorder.submit(matrices, collector);
  }

  /** Recorded drawing */
  class State extends BlockEntityRenderState {
    private final RenderRecorder recorder = new RenderRecorder();
  }
}
