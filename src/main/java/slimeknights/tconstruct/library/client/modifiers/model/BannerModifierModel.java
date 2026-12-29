package slimeknights.tconstruct.library.client.modifiers.model;

import slimeknights.mantle.client.model.util.SpriteLayer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.nbt.IModDataView;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.modules.cosmetic.BannerModule;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Modifier model that renders all banner patterns on a tool */
public record BannerModifierModel(@Nullable Identifier smallPrefix, @Nullable Identifier largePrefix) implements ModifierModel {
  public static final RecordLoadable<BannerModifierModel> LOADER = RecordLoadable.create(
    Loadables.RESOURCE_LOCATION.nullableField("prefix", BannerModifierModel::smallPrefix),
    Loadables.RESOURCE_LOCATION.nullableField("prefix_large", BannerModifierModel::largePrefix),
    BannerModifierModel::new);

  @Override
  public RecordLoadable<? extends ModifierModel> getLoader() {
    return LOADER;
  }

  @Override
  public void validate(Function<Identifier,TextureAtlasSprite> spriteGetter) {
    // since these are dynamically loaded, condition based on the config option
    // patterns come from the datapack, so they are not known when this runs
  }

  @Override
  public Object getCacheKey(IToolStackView tool, ModifierEntry modifier) {
    return tool.getPersistentData().getInt(BannerModule.cacheKey(modifier.getId()));
  }

  @Override
  public void addQuads(IToolStackView tool, ModifierEntry modifier, Function<Identifier,TextureAtlasSprite> spriteGetter, boolean isLarge, int startTintIndex, Consumer<SpriteLayer> quadConsumer) {
    Identifier prefix = isLarge ? largePrefix : smallPrefix;
    if (prefix != null) {
      IModDataView modData = tool.getPersistentData();
      Identifier key = BannerModule.patternKey(modifier.getId());
      if (modData.contains(key, CompoundTag.TAG_LIST)) {
        ListTag list = modData.getList(key, ListTag.TAG_COMPOUND);
        // iterate all patterns
        for (int i = 0; i < list.size(); i++) {
          CompoundTag tag = list.getCompoundOrEmpty(i);
          Identifier pattern = Identifier.tryParse(tag.getStringOr(BannerModule.KEY_PATTERN, ""));
          int color = tag.getIntOr(BannerModule.KEY_COLOR, -1);
          if (pattern != null) {
              TextureAtlasSprite sprite = spriteGetter.apply(prefix.withSuffix(MaterialRenderInfo.getSuffix(pattern)));
              // skip if sprite is missing - deals with modded patterns that we haven't made textures for
              if (!MissingTextureAtlasSprite.getLocation().equals(sprite.contents().name())) {
                quadConsumer.accept(new SpriteLayer(color, -1, sprite, 0));
              }
          }
        }
      }
    }
  }
}
