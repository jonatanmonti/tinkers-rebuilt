package slimeknights.tconstruct.tools.client.material;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.projectile.FishingHook;
import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.tools.entity.CombatFishingHook;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Fishing hook with the texture of its material */
public class CombatFishingHookRenderer extends FishingHookRenderer {
  private static final String BASE = "textures/tinker_armor/fishing_hook/material";
  private static final Map<MaterialVariantId,MaterialTexture> TEXTURE_CACHE = new HashMap<>();

  public CombatFishingHookRenderer(EntityRendererProvider.Context context) {
    super(context);
  }

  /** Clears the textures, used when resources reload */
  public static void clearCache() {
    TEXTURE_CACHE.clear();
  }

  @Nullable
  private static RenderType tryTexture(String suffix) {
    Identifier texture = TConstruct.getResource(BASE + suffix + ".png");
    return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent() ? RenderTypes.entityCutout(texture) : null;
  }

  private static MaterialTexture findTexture(MaterialVariantId material) {
    int color = -1;
    int luminosity = 0;
    Optional<MaterialRenderInfo> found = MaterialRenderInfoLoader.INSTANCE.getRenderInfo(material);
    if (found.isPresent()) {
      MaterialRenderInfo info = found.get();
      luminosity = info.luminosity();
      // first try untinted
      Identifier untinted = info.texture();
      if (untinted != null) {
        RenderType texture = tryTexture('_' + untinted.getNamespace() + '_' + untinted.getPath());
        if (texture != null) {
          return new MaterialTexture(texture, -1, luminosity);
        }
      }
      // fallback to tinted
      color = info.vertexColor();
      for (String fallback : info.fallbacks()) {
        RenderType texture = tryTexture('_' + fallback);
        if (texture != null) {
          return new MaterialTexture(texture, color, luminosity);
        }
      }
    }
    return new MaterialTexture(RenderTypes.entityCutout(TConstruct.getResource(BASE + ".png")), color, luminosity);
  }

  @Override
  public FishingHookRenderState createRenderState() {
    return new State();
  }

  @Override
  public void extractRenderState(FishingHook hook, FishingHookRenderState state, float partialTicks) {
    super.extractRenderState(hook, state, partialTicks);
    ((State)state).texture = TEXTURE_CACHE.computeIfAbsent(((CombatFishingHook)hook).getMaterial(), CombatFishingHookRenderer::findTexture);
  }

  @Override
  public void submit(FishingHookRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    MaterialTexture texture = ((State)state).texture;
    int light = FluidRenderer.withBlockLight(state.lightCoords, texture.luminosity);
    matrices.pushPose();
    matrices.scale(0.5F, 0.5F, 0.5F);
    matrices.rotate(camera.orientation);
    collector.submitCustomGeometry(matrices, texture.type, (pose, buffer) -> {
      vertex(buffer, pose, texture.color, light, 0, 0);
      vertex(buffer, pose, texture.color, light, 1, 0);
      vertex(buffer, pose, texture.color, light, 1, 1);
      vertex(buffer, pose, texture.color, light, 0, 1);
    });
    matrices.popPose();
    // line, same as vanilla
    float x = (float)state.lineOriginOffset.x;
    float y = (float)state.lineOriginOffset.y;
    float z = (float)state.lineOriginOffset.z;
    float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    collector.submitCustomGeometry(matrices, RenderTypes.lines(), (pose, buffer) -> {
      for (int i = 0; i < 16; i++) {
        FishingHookRenderer.stringVertex(x, y, z, buffer, pose, i / 16f, (i + 1) / 16f, width);
        FishingHookRenderer.stringVertex(x, y, z, buffer, pose, (i + 1) / 16f, i / 16f, width);
      }
    });
  }

  private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, int color, int light, int x, int y) {
    buffer.addVertex(pose, x - 0.5F, y - 0.5F, 0).setColor(color).setUv(x, 1 - y).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
  }

  private record MaterialTexture(RenderType type, int color, int luminosity) {}

  private static class State extends FishingHookRenderState {
    private MaterialTexture texture;
  }
}
