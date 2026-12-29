package slimeknights.tconstruct.library.client.armor.texture;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.level.Level;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.tools.modules.cosmetic.TrimModule;

/** Draws the armor trim of the trim modifier */
public record TrimArmorTextureSupplier(ModifierId modifier, Identifier patternKey, Identifier materialKey) implements ArmorTextureSupplier {
  public static final RecordLoadable<TrimArmorTextureSupplier> LOADER = RecordLoadable.create(ModifierId.PARSER.defaultField("modifier", TinkerModifiers.trim.getId(), TrimArmorTextureSupplier::modifier), TrimArmorTextureSupplier::new);

  public TrimArmorTextureSupplier(ModifierId modifier) {
    this(modifier, TrimModule.patternKey(modifier), TrimModule.materialKey(modifier));
  }

  @Override
  public ArmorTexture getArmorTexture(ItemStack stack, TextureType textureType) {
    Level level = Minecraft.getInstance().level;
    if (textureType != TextureType.WINGS && level != null) {
      Identifier patternId = Identifier.tryParse(ModifierUtil.getPersistentString(stack, patternKey));
      Identifier materialId = Identifier.tryParse(ModifierUtil.getPersistentString(stack, materialKey));
      if (patternId != null && materialId != null) {
        TrimPattern pattern = level.registryAccess().lookupOrThrow(Registries.TRIM_PATTERN).getValue(patternId);
        TrimMaterial material = level.registryAccess().lookupOrThrow(Registries.TRIM_MATERIAL).getValue(materialId);
        if (pattern != null && material != null) {
          String folder = (textureType == TextureType.LEGGINGS ? LayerType.HUMANOID_LEGGINGS : LayerType.HUMANOID).trimAssetPrefix();
          // the manager caches the texture for us
          return new TrimArmorTexture(Minecraft.getInstance().getPalettedTextureManager().getOrPrepare(pattern.assetId().withPrefix(folder + '/'), material.paletteId()), pattern.decal());
        }
      }
    }
    return ArmorTexture.EMPTY;
  }

  @Override
  public RecordLoadable<TrimArmorTextureSupplier> getLoader() {
    return LOADER;
  }

  /** Texture using a palette from the trim material */
  private record TrimArmorTexture(PalettedTextureManager.Handle texture, boolean decal) implements ArmorTexture {
    @Override
    public <S> void submit(Model<? super S> model, S state, PoseStack matrices, OrderedSubmitNodeCollector collector, int light, int outline, boolean hasGlint) {
      collector.submitModel(model, state, matrices, RenderTypes.armorTrim(texture.textureLocation(), decal), light, OverlayTexture.NO_OVERLAY, -1, texture, outline);
    }
  }
}
