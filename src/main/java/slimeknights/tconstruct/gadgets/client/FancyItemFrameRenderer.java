package slimeknights.tconstruct.gadgets.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.gadgets.entity.FancyItemFrameEntity;
import slimeknights.tconstruct.gadgets.entity.FrameType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Item frame with a model for each type */
public class FancyItemFrameRenderer extends EntityRenderer<FancyItemFrameEntity,FancyItemFrameRenderer.State> {
  private static final Map<FrameType,ExtraModelKey<BlockStateModel>> MODELS = new EnumMap<>(FrameType.class);
  private static final Map<FrameType,ExtraModelKey<BlockStateModel>> MAP_MODELS = new EnumMap<>(FrameType.class);

  private final ItemModelResolver itemModelResolver;
  private final MapRenderer mapRenderer;

  public FancyItemFrameRenderer(EntityRendererProvider.Context context) {
    super(context);
    this.itemModelResolver = context.getItemModelResolver();
    this.mapRenderer = context.getMapRenderer();
  }

  /** Asks the game to load the models of the frames */
  public static void registerModels() {
    for (FrameType type : FrameType.values()) {
      MODELS.put(type, ExtraModelKey.create(() -> "tconstruct frame " + type));
      MAP_MODELS.put(type, ExtraModelKey.create(() -> "tconstruct map frame " + type));
    }
    ModelLoadingPlugin.register(context -> {
      for (FrameType type : FrameType.values()) {
        String name = "block/frame/" + (type == FrameType.REVERSED_GOLD ? FrameType.GOLD : type).getSerializedName();
        context.addModel(MODELS.get(type), SimpleUnbakedExtraModel.blockStateModel(TConstruct.getResource(name)));
        context.addModel(MAP_MODELS.get(type), SimpleUnbakedExtraModel.blockStateModel(TConstruct.getResource(name + "_map")));
      }
    });
  }

  @Override
  protected int getBlockLightLevel(FancyItemFrameEntity frame, BlockPos pos) {
    int light = super.getBlockLightLevel(frame, pos);
    return frame.getFrameType() == FrameType.MANYULLYN ? Math.max(7, light) : light;
  }

  @Override
  public State createRenderState() {
    return new State();
  }

  @Override
  public Vec3 getRenderOffset(State state) {
    return new Vec3(state.direction.getStepX() * 0.3F, -0.25, state.direction.getStepZ() * 0.3F);
  }

  @Override
  protected boolean shouldShowName(FancyItemFrameEntity frame, double distanceSq) {
    return !Minecraft.getInstance().gui.hud.isHidden() && this.entityRenderDispatcher.crosshairPickEntity == frame && frame.getItem().getCustomName() != null;
  }

  @Override
  protected Component getNameTag(FancyItemFrameEntity frame) {
    return frame.getItem().getHoverName();
  }

  @Override
  public void extractRenderState(FancyItemFrameEntity frame, State state, float partialTicks) {
    super.extractRenderState(frame, state, partialTicks);
    state.type = frame.getFrameType();
    state.direction = frame.getDirection();
    state.rotation = frame.getRotation();
    ItemStack stack = frame.getItem();
    this.itemModelResolver.updateForNonLiving(state.item, stack, ItemDisplayContext.FIXED, frame);
    state.mapId = null;
    if (!stack.isEmpty()) {
      MapId id = frame.getFramedMapId(stack);
      if (id != null) {
        MapItemSavedData data = frame.level().getMapData(id);
        if (data != null) {
          this.mapRenderer.extractRenderState(id, data, state.mapRenderState);
          state.mapId = id;
        }
      }
    }
    // clear does not render the frame if filled
    state.parts.clear();
    if (!state.isInvisible && (state.type != FrameType.CLEAR || stack.isEmpty())) {
      BlockStateModel model = Minecraft.getInstance().getModelManager().getModel((state.mapId != null ? MAP_MODELS : MODELS).get(state.type));
      if (model != null) {
        model.collectParts(RandomSource.create(42), state.parts);
      }
    }
  }

  @Override
  public void submit(State state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    super.submit(state, matrices, collector, camera);
    matrices.pushPose();
    Direction direction = state.direction;
    Vec3 offset = this.getRenderOffset(state);
    matrices.translate(direction.getStepX() * 0.46875 - offset.x, direction.getStepY() * 0.46875 - offset.y, direction.getStepZ() * 0.46875 - offset.z);
    boolean horizontal = direction.getAxis().isHorizontal();
    matrices.rotateDegrees(Axis.XP, horizontal ? 0 : -90 * direction.getAxisDirection().getStep());
    matrices.rotateDegrees(Axis.YP, horizontal ? 180 - direction.toYRot() : 180);
    if (!state.parts.isEmpty()) {
      matrices.pushPose();
      matrices.translate(-0.5F, -0.5F, -0.5F);
      collector.submitBlockModel(matrices, Sheets.cutoutBlockItemSheet(), state.parts, new int[0], state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
      matrices.popPose();
    }
    matrices.translate(0, 0, 0.4375F);
    // some frames have twice the rotations
    int light = state.type == FrameType.MANYULLYN ? 0x00F000F0 : state.lightCoords;
    float step = state.type.hasMoreRotations() ? 360 / 16f : 360 / 8f;
    if (state.mapId != null) {
      matrices.rotateDegrees(Axis.ZP, (state.rotation + 2) % 4 * 90);
      matrices.scale(0.0078125F, 0.0078125F, 0.0078125F);
      matrices.translate(-64, -64, -1);
      this.mapRenderer.submit(state.mapRenderState, matrices, collector, true, light);
    } else if (!state.item.isEmpty()) {
      matrices.rotateDegrees(Axis.ZP, state.rotation * step);
      float scale = state.type == FrameType.CLEAR ? 0.75f : 0.5f;
      matrices.scale(scale, scale, scale);
      state.item.submit(matrices, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
    }
    matrices.popPose();
  }

  public static class State extends ItemFrameRenderState {
    private FrameType type = FrameType.GOLD;
    private final List<BlockStateModelPart> parts = new ArrayList<>();
  }
}
