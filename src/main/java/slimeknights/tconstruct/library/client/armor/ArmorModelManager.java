package slimeknights.tconstruct.library.client.armor;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads the layers of worn armor */
public class ArmorModelManager {
  public static final String FOLDER = "tinkering/armor_models";
  private static final FileToIdConverter FILES = FileToIdConverter.json(FOLDER);
  private static Map<Identifier,ArmorModel> models = Map.of();

  private ArmorModelManager() {}

  /** Layers of a single armor set */
  public record ArmorModel(List<ArmorTextureSupplier> layers) {
    public static final ArmorModel EMPTY = new ArmorModel(List.of());
    public static final RecordLoadable<ArmorModel> LOADABLE = RecordLoadable.create(ArmorTextureSupplier.LOADER.list(1).requiredField("layers", ArmorModel::layers), ArmorModel::new);
  }

  /** Loads all models. Must run after material render info */
  public static void load(ResourceManager manager) {
    // the suppliers check which textures exist in their constructors
    ArmorTextureSupplier.TEXTURE_VALIDATOR.clear();
    ArmorTextureSupplier.TEXTURE_VALIDATOR.getResources(manager);

    Map<Identifier,ArmorModel> loaded = new HashMap<>();
    for (Map.Entry<Identifier,Resource> entry : FILES.listMatchingResources(manager).entrySet()) {
      Identifier key = FILES.fileToId(entry.getKey());
      try (Reader reader = entry.getValue().openAsReader()) {
        JsonElement json = JsonParser.parseReader(reader);
        loaded.put(key, ArmorModel.LOADABLE.convert(json, key.toString()));
      } catch (IOException | JsonParseException e) {
        TConstruct.LOG.error("Failed to load armor model from {}", key, e);
      }
    }
    models = loaded;
    TConstruct.LOG.info("Loaded {} armor models", loaded.size());
  }

  /** Gets the model with the given name */
  public static ArmorModel getModel(Identifier name) {
    return models.getOrDefault(name, ArmorModel.EMPTY);
  }
}
