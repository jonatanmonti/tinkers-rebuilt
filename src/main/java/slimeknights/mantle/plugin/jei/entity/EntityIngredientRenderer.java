package slimeknights.mantle.plugin.jei.entity;

import lombok.RequiredArgsConstructor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.platform.client.gui.GuiGraphics;
import slimeknights.mantle.plugin.jei.SimpleIngredientRenderer;
import slimeknights.mantle.recipe.ingredient.EntityIngredient.EntityInput;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Renderer for entity type ingredients */
@RequiredArgsConstructor
public class EntityIngredientRenderer implements SimpleIngredientRenderer<EntityInput> {
  /** Entity types that will not render, as they either errored or are the wrong type */
  private static final Set<EntityType<?>> IGNORED_ENTITIES = new HashSet<>();

  /** Square size of the renderer in pixels */
  private final int size;
  /** Cache of entities for each entity type */
  private final Map<EntityType<?>,Entity> entities = new HashMap<>();

  @Override
  public int getWidth() {
    return size;
  }

  @Override
  public int getHeight() {
    return size;
  }

  @Override
  public void render(GuiGraphicsExtractor graphics, @Nullable EntityInput input) {
    if (input == null) {
      return;
    }
    Minecraft minecraft = Minecraft.getInstance();
    Level level = minecraft.level;
    EntityType<?> type = input.type();
    if (level != null && !IGNORED_ENTITIES.contains(type)) {
      // catch exceptions drawing the entity to be safe, any caught exceptions blacklist the entity
      try {
        // players cannot be created using the type, but we can use the client player
        // side effect is it renders armor/items
        Entity entity = type == EntityTypes.PLAYER ? minecraft.player : entities.computeIfAbsent(type, t -> create(t, level));
        // only can draw living entities, plus non-living ones don't get recipes anyways
        if (entity instanceof LivingEntity living) {
          renderEntity(graphics, living);
          return;
        }
      } catch (Exception e) {
        Mantle.logger.error("Error drawing entity {}", BuiltInRegistries.ENTITY_TYPE.getKey(type), e);
      }
      IGNORED_ENTITIES.add(type);
      entities.remove(type);
    }

    // fallback, draw the spawn egg or the missing texture
    int offset = (size - 16) / 2;
    GuiGraphics gui = new GuiGraphics(graphics);
    gui.blit(offset, offset, 0, 16, 16, GuiGraphics.getSprite(Mantle.getResource("item/missingno")));
  }

  /** Creates an entity just for show */
  @Nullable
  private static Entity create(EntityType<?> type, Level level) {
    Entity entity = type.create(level, EntitySpawnReason.LOAD);
    if (entity != null) {
      // the renderer asks for the ID, which is only set when added to the world
      entity.setId(-1 - BuiltInRegistries.ENTITY_TYPE.getId(type));
    }
    return entity;
  }

  /** Draws the entity so it fits in the slot */
  private void renderEntity(GuiGraphicsExtractor graphics, LivingEntity entity) {
    EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity).createRenderState(entity, 1);
    state.shadowPieces.clear();
    state.outlineColor = 0;
    if (state instanceof LivingEntityRenderState living) {
      living.bodyRot = 180 + 30;
      living.yRot = 30;
      living.xRot = 0;
      living.walkAnimationSpeed = 0;
    }
    // scale down large mobs, but don't scale up small ones
    float height = state.boundingBoxHeight;
    float width = state.boundingBoxWidth;
    // as they are rotated they need more space than their box, more so for the wide ones
    float scale = size / Math.max(2.2f, Math.max(height * 1.2f, width * 1.7f));

    // the game draws entities apart, ignoring the position of the recipe, so give it the place in the screen
    Matrix3x2f pose = new Matrix3x2f(graphics.pose());
    int left = Math.round(pose.m20());
    int top = Math.round(pose.m21());
    int right = Math.round(pose.m20() + size * pose.m00());
    int bottom = Math.round(pose.m21() + size * pose.m11());
    // small ones stand on the bottom of the slot
    float offset = size / scale / 2;
    graphics.entity(state, scale * pose.m00(), new Vector3f(0, offset, 0), new Quaternionf().rotateZ((float)Math.PI).rotateX((float)Math.toRadians(10)), null, left, top, right, bottom);
  }

  @Override
  public List<Component> getTooltip(EntityInput ingredient, TooltipFlag flag) {
    EntityType<?> type = ingredient.type();
    List<Component> tooltip = new ArrayList<>();
    tooltip.add(type.getDescription());
    if (flag.isAdvanced()) {
      tooltip.add(Component.literal(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()).withStyle(ChatFormatting.DARK_GRAY));
    }
    return tooltip;
  }
}
