package slimeknights.tconstruct.library.client.data.material;

import lombok.Getter;
import net.minecraft.resources.Identifier;
import slimeknights.tconstruct.library.client.data.spritetransformer.ISpriteTransformer;
import slimeknights.tconstruct.library.client.materials.MaterialGeneratorInfo;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import java.util.List;
import java.util.Set;

/** Data for material rendering */
public class MaterialSpriteInfo extends MaterialGeneratorInfo {
  /** Material texture name for the material */
  @Getter
  private transient final Identifier texture;
  /** List of fallbacks, first present one will be the base for building. If none exist, uses the default base */
  @Getter
  private transient final String[] fallbacks;

  public MaterialSpriteInfo(Identifier texture, String[] fallbacks, MaterialGeneratorInfo generatorJson) {
    super(generatorJson);
    this.texture = texture;
    this.fallbacks = fallbacks;
  }

  public MaterialSpriteInfo(Identifier texture, String[] fallbacks, ISpriteTransformer transformer, Set<MaterialStatsId> supportedStats, boolean variant) {
    super(transformer, supportedStats, false, variant);
    this.texture = texture;
    this.fallbacks = fallbacks;
  }

  @Override
  public boolean supportStatType(MaterialStatsId statType) {
    if (super.supportStatType(statType)) {
      return true;
    }
    // if material registry is loaded and we are not ignoring it, allow checking that
    if (!ignoreMaterialStats && MaterialRegistry.isFullyLoaded()) {
      return  MaterialRegistry.getInstance().getMaterialStats(new MaterialId(texture), statType).isPresent();
    }
    return false;
  }
}
