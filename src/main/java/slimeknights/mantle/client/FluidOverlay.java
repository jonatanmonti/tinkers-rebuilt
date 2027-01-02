package slimeknights.mantle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import slimeknights.mantle.fluid.texture.FluidTexture;
import slimeknights.mantle.fluid.texture.FluidTextureManager;
import slimeknights.mantle.platform.fluids.FluidPhysics;
import slimeknights.mantle.platform.fluids.FluidType;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** What the player sees from inside our fluids and our transparent blocks */
public class FluidOverlay {
  private FluidOverlay() {}

  /** Texture covering the screen */
  private record Overlay(Identifier texture, float u0, float v0, float u1, float v1, int color) {}

  /** Overlay for the fluid at the eyes */
  @Nullable
  private static Overlay fluid;
  /** Overlay for the transparent block at the eyes */
  @Nullable
  private static Overlay block;

  /** Clears the overlays from the last frame */
  public static void reset() {
    fluid = null;
    block = null;
  }

  /** Gets the brightness at the eyes of the player */
  private static float brightness(LocalPlayer player) {
    BlockPos pos = BlockPos.containing(player.getEyePosition());
    return Lightmap.getBrightness(player.level().dimensionType(), player.level().getMaxLocalRawBrightness(pos));
  }

  /** Finds the overlay for the fluid at the eyes */
  public static void extractFluid(LocalPlayer player) {
    if (player.isSpectator() || player.isSleeping() || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
      return;
    }
    FluidType type = FluidPhysics.atPoint(player.level(), player.getEyePosition());
    if (type != null) {
      FluidTexture data = FluidTextureManager.getData(type);
      if (data.camera() != null) {
        int color = data.color();
        float light = brightness(player);
        float u = -player.getYRot() / 64, v = player.getXRot() / 64;
        fluid = new Overlay(data.camera(), u, v, u + 4, v + 4, ARGB.colorFromFloat(
          data.cameraOpacity() * ARGB.alpha(color) / 255f, light * ARGB.red(color) / 255f, light * ARGB.green(color) / 255f, light * ARGB.blue(color) / 255f));
      }
    }
  }

  /** Finds the overlay for a transparent block, used instead of the dark one from the game */
  public static void extractBlock(LocalPlayer player, BlockState state) {
    float width = player.getBbWidth() * 0.8f;
    AABB eyes = AABB.ofSize(player.getEyePosition(), width, 1.0E-6D, width);
    // the game may use a block we are not quite touching, as many are not full
    for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(eyes.minX, eyes.minY, eyes.minZ), BlockPos.containing(eyes.maxX, eyes.maxY, eyes.maxZ))) {
      if (player.level().getBlockState(pos) == state
          && Shapes.joinIsNotEmpty(state.getShape(player.level(), pos).move(pos.getX(), pos.getY(), pos.getZ()), Shapes.create(eyes), BooleanOp.AND)) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
        float light = brightness(player);
        block = new Overlay(sprite.atlasLocation(), sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(), ARGB.colorFromFloat(1, light, light, light));
        return;
      }
    }
  }

  /** Draws the overlays */
  public static void submit(SubmitNodeCollector collector) {
    submit(collector, block);
    submit(collector, fluid);
  }

  /** Draws a single overlay */
  private static void submit(SubmitNodeCollector collector, @Nullable Overlay overlay) {
    if (overlay != null) {
      collector.submitCustomGeometry(new PoseStack(), RenderTypes.blockScreenEffect(overlay.texture), (pose, builder) -> {
        Matrix4f matrix = pose.pose();
        builder.addVertex(matrix, -1, -1, -0.5f).setUv(overlay.u1, overlay.v1).setColor(overlay.color);
        builder.addVertex(matrix,  1, -1, -0.5f).setUv(overlay.u0, overlay.v1).setColor(overlay.color);
        builder.addVertex(matrix,  1,  1, -0.5f).setUv(overlay.u0, overlay.v0).setColor(overlay.color);
        builder.addVertex(matrix, -1,  1, -0.5f).setUv(overlay.u1, overlay.v0).setColor(overlay.color);
      });
    }
  }


  /* Fog */

  /** Adds our fog before the one from the air */
  public static List<FogEnvironment> addFog(List<FogEnvironment> original) {
    List<FogEnvironment> list = new ArrayList<>(original);
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i) instanceof AtmosphericFogEnvironment air) {
        list.add(i, new Fog(air));
        break;
      }
    }
    return List.copyOf(list);
  }

  /** Fog inside our fluids, tints the fog from the air and brings it closer */
  private static class Fog extends FogEnvironment {
    private final FogEnvironment air;

    private Fog(FogEnvironment air) {
      this.air = air;
    }

    /** Gets the texture for the fluid at the camera */
    @Nullable
    private static FluidTexture getFluid() {
      Minecraft minecraft = Minecraft.getInstance();
      Camera camera = minecraft.gameRenderer.mainCamera();
      if (minecraft.level == null || camera == null) {
        return null;
      }
      FluidType type = FluidPhysics.atPoint(minecraft.level, camera.position());
      return type == null ? null : FluidTextureManager.getData(type);
    }

    @Override
    public boolean isApplicable(@Nullable FogType fogType, Entity entity) {
      return fogType == FogType.NONE && getFluid() != null;
    }

    @Override
    public Vector3fc getBaseColor(ClientLevel level, Camera camera, int renderDistance, float partialTicks) {
      Vector3f color = new Vector3f(air.getBaseColor(level, camera, renderDistance, partialTicks));
      FluidTexture data = getFluid();
      if (data != null && data.fogColor() != -1) {
        color.mul(ARGB.vector3fFromRGB24(data.fogColor()));
      }
      return color;
    }

    @Override
    public void setupFog(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker deltaTracker) {
      air.setupFog(fog, camera, level, renderDistance, deltaTracker);
      FluidTexture data = getFluid();
      if (data != null && data.fogShape() != null) {
        fog.environmentalStart = Math.min(fog.environmentalStart, data.fogStart());
        fog.environmentalEnd = Math.min(fog.environmentalEnd, data.fogEnd());
        fog.skyEnd = Math.min(fog.skyEnd, data.fogEnd());
        fog.cloudEnd = Math.min(fog.cloudEnd, data.fogEnd());
      }
    }
  }
}
