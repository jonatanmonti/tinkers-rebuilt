package slimeknights.tconstruct.library.client.model.tools;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import slimeknights.mantle.client.model.LayeredItemModel;
import slimeknights.mantle.client.model.util.SpriteLayer;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo.TintedSprite;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.client.modifiers.IBakedModifierModel;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelMap;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelMapManager;
import slimeknights.tconstruct.library.client.modifiers.model.ModifierModel;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.recipe.worktable.ModifierSetWorktableRecipe;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.MaterialIdNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Model for tools, made of a sprite for each part and modifier */
public class ToolItemModel extends LayeredItemModel {
  /** Modifiers in this set are hidden from the model */
  private static final Identifier INVISIBLE_MODIFIERS = TConstruct.getResource("invisible_modifiers");

  private final Unbaked data;
  /** Models for the modifiers, fetched on first use as they load along with the models */
  @Nullable
  private ModifierModelMap modifiers;

  private ToolItemModel(BakingContext context, Matrix4fc transformation, Unbaked data) {
    super(context, data.base, transformation, data.large ? new Matrix4f().translate((data.offsetX - 8) / 32, (-data.offsetY - 8) / 32, 0).scale(2, 2, 1) : null);
    this.data = data;
  }

  private ModifierModelMap modifiers() {
    if (modifiers == null) {
      modifiers = ModifierModelMapManager.INSTANCE.getModelsForTool(sprites, data.modifierMaps);
    }
    return modifiers;
  }

  @Override
  protected boolean isLarge(ItemDisplayContext context) {
    // large sprites have too much detail for places where the item is small
    return data.large && context != ItemDisplayContext.GUI && context != ItemDisplayContext.GROUND && context != ItemDisplayContext.FIXED && context != ItemDisplayContext.ON_SHELF && context != ItemDisplayContext.HEAD;
  }

  private static Set<ModifierId> getHidden(IToolStackView tool) {
    return ModifierSetWorktableRecipe.getModifierSet(tool.getPersistentData(), INVISIBLE_MODIFIERS);
  }

  @Override
  protected Object getKey(ItemStack stack) {
    IToolStackView tool = ToolStack.from(stack);
    ModifierModelMap models = modifiers();
    List<Object> key = new ArrayList<>();
    key.add(MaterialIdNBT.from(stack).getMaterials());
    if (!models.isEmpty()) {
      Set<ModifierId> hidden = getHidden(tool);
      for (ModifierEntry entry : tool.getUpgrades()) {
        if (!hidden.contains(entry.getId())) {
          IBakedModifierModel model = models.get(entry.getId());
          Object modelKey = model == null ? null : model.getCacheKey(tool, entry);
          if (modelKey != null) {
            key.add(modelKey);
          }
        }
      }
      for (ModifierModel model : models.sortedConstant()) {
        Object modelKey = model.getCacheKey(tool, ModifierEntry.EMPTY);
        if (modelKey != null) {
          key.add(modelKey);
        }
      }
    }
    return key;
  }

  @Override
  protected void addLayers(ItemStack stack, boolean large, List<SpriteLayer> layers) {
    IToolStackView tool = ToolStack.from(stack);
    List<MaterialVariantId> materials = MaterialIdNBT.from(stack).getMaterials();
    for (Part part : data.parts) {
      Identifier texture = data.textures.get(large ? "large_" + part.name : part.name);
      if (texture == null) {
        continue;
      }
      if (part.index >= 0) {
        TintedSprite sprite = MaterialRenderInfoLoader.getMaterialSprite(sprites, texture, part.index < materials.size() ? materials.get(part.index) : MaterialId.UNKNOWN);
        layers.add(new SpriteLayer(sprite.color(), -1, sprite.sprite(), sprite.emissivity()));
      } else {
        layers.add(new SpriteLayer(-1, -1, sprites.apply(texture), 0));
      }
    }
    // the models add from top to bottom, so need to reverse them
    ModifierModelMap models = modifiers();
    if (!models.isEmpty()) {
      List<SpriteLayer> extra = new ArrayList<>();
      Set<ModifierId> hidden = getHidden(tool);
      List<ModifierEntry> upgrades = tool.getUpgrades().getModifiers();
      for (int i = upgrades.size() - 1; i >= 0; i--) {
        ModifierEntry entry = upgrades.get(i);
        IBakedModifierModel model = hidden.contains(entry.getId()) ? null : models.get(entry.getId());
        if (model != null) {
          addModel(model, tool, entry, large, extra);
        }
      }
      for (ModifierModel model : models.sortedConstant()) {
        addModel(model, tool, ModifierEntry.EMPTY, large, extra);
      }
      Collections.reverse(extra);
      layers.addAll(extra);
    }
    // missing textures for the modifier are not that relevant, just skip them
    layers.removeIf(layer -> layers.size() > 1 && isMissing(layer.sprite()));
  }

  private void addModel(IBakedModifierModel model, IToolStackView tool, ModifierEntry entry, boolean large, List<SpriteLayer> layers) {
    model.addQuads(tool, entry, sprites, large, 0, layer -> layers.add(layer.tintIndex() == -1 ? layer : new SpriteLayer(model.getTint(tool, entry, layer.tintIndex()), -1, layer.sprite(), layer.emissivity(), layer.mask())));
  }

  /** Part of the tool. If the index is not negative its the index of the material */
  public record Part(String name, int index) {
    private static final Codec<Part> CODEC = RecordCodecBuilder.create(inst -> inst.group(
      Codec.STRING.fieldOf("name").forGetter(Part::name),
      Codec.INT.optionalFieldOf("index", -1).forGetter(Part::index)
    ).apply(inst, Part::new));
  }

  public record Unbaked(Identifier base, Map<String,Identifier> textures, List<Part> parts, List<Identifier> modifierMaps, boolean large, float offsetX, float offsetY) implements ItemModel.Unbaked {
    public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
      Codec.unboundedMap(Codec.STRING, Identifier.CODEC).fieldOf("textures").forGetter(Unbaked::textures),
      Part.CODEC.listOf().optionalFieldOf("parts", List.of(new Part("tool", -1))).forGetter(Unbaked::parts),
      Identifier.CODEC.listOf().optionalFieldOf("modifier_maps", List.of()).forGetter(Unbaked::modifierMaps),
      Codec.BOOL.optionalFieldOf("large", false).forGetter(Unbaked::large),
      Codec.FLOAT.optionalFieldOf("offset_x", 0f).forGetter(Unbaked::offsetX),
      Codec.FLOAT.optionalFieldOf("offset_y", 0f).forGetter(Unbaked::offsetY)
    ).apply(inst, Unbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public ItemModel bake(BakingContext context, Matrix4fc transformation) {
      return new ToolItemModel(context, transformation, this);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(base);
    }
  }
}
