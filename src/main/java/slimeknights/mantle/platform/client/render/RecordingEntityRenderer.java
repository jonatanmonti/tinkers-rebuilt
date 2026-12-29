package slimeknights.mantle.platform.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;

/** Entity renderer that draws using the entity directly */
public abstract class RecordingEntityRenderer<T extends Entity> extends EntityRenderer<T,RecordingEntityRenderer.State> {
  protected RecordingEntityRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  /** Draws the entity */
  protected abstract void render(T entity, float partialTicks, PoseStack matrices, RenderRecorder buffer, int light);

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(T entity, State state, float partialTicks) {
    super.extractRenderState(entity, state, partialTicks);
    state.recorder.clear();
    render(entity, partialTicks, new PoseStack(), state.recorder, getPackedLightCoords(entity, partialTicks));
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    state.recorder.submit(matrices, collector);
    super.submit(state, matrices, collector, camera);
  }

  /** Recorded drawing */
  public static class State extends EntityRenderState {
    private final RenderRecorder recorder = new RenderRecorder();
  }
}
