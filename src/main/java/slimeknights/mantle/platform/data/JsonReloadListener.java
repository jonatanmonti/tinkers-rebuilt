package slimeknights.mantle.platform.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import slimeknights.mantle.Mantle;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

/** Datapack listener reading all JSON files in a folder, unlike the vanilla one it gives the raw JSON */
public abstract class JsonReloadListener extends ContextReloadListener<Map<Identifier,JsonElement>> {
  private final Gson gson;
  private final String folder;

  public JsonReloadListener(Gson gson, String folder) {
    this.gson = gson;
    this.folder = folder;
  }

  @Override
  protected Map<Identifier,JsonElement> prepare(ResourceManager manager) {
    return scan(manager, folder, gson);
  }

  /** Reads all JSON files in the folder */
  public static Map<Identifier,JsonElement> scan(ResourceManager manager, String folder, Gson gson) {
    Map<Identifier,JsonElement> map = new HashMap<>();
    FileToIdConverter converter = FileToIdConverter.json(folder);
    for (Entry<Identifier,Resource> entry : converter.listMatchingResources(manager).entrySet()) {
      Identifier id = converter.fileToId(entry.getKey());
      try (Reader reader = entry.getValue().openAsReader()) {
        map.put(id, GsonHelper.fromJson(gson, reader, JsonElement.class));
      } catch (IllegalArgumentException | IOException | JsonParseException e) {
        Mantle.logger.error("Couldn't parse data file {} from {}", id, entry.getKey(), e);
      }
    }
    return map;
  }
}
