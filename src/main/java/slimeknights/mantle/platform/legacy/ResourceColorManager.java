package slimeknights.mantle.platform.legacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import slimeknights.mantle.Mantle;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

/** Colors loaded from {@code mantle/colors.json} in resource packs. In the dedicated server everything is white. */
public class ResourceColorManager implements ResourceManagerReloadListener {
  public static final ResourceColorManager INSTANCE = new ResourceColorManager();
  public static final TextColor WHITE = TextColor.fromRgb(-1);
  private static final String COLORS_PATH = "mantle/colors.json";
  private static volatile Map<String,TextColor> colors = Map.of();

  private ResourceColorManager() {}

  private static void parseRecursive(String prefix, JsonObject json, Map<String,TextColor> map) {
    for (Entry<String,JsonElement> entry : json.entrySet()) {
      JsonElement element = entry.getValue();
      String name = prefix + entry.getKey();
      if (element.isJsonNull()) {
        continue; // used for comments
      }
      if (element.isJsonObject()) {
        parseRecursive(name + ".", element.getAsJsonObject(), map);
      } else {
        String text = GsonHelper.convertToString(element, name);
        TextColor.parseColor(text.startsWith("#") ? text : '#' + text)
                 .ifSuccess(color -> map.putIfAbsent(name, color))
                 .ifError(error -> Mantle.logger.error("Color {} has invalid value {}: {}", name, text, error.message()));
      }
    }
  }

  @Override
  public void onResourceManagerReload(ResourceManager manager) {
    Map<String,TextColor> map = new HashMap<>();
    for (String namespace : manager.getNamespaces()) {
      for (Resource resource : manager.getResourceStack(net.minecraft.resources.Identifier.fromNamespaceAndPath(namespace, COLORS_PATH)).reversed()) {
        try (Reader reader = resource.openAsReader()) {
          parseRecursive("", GsonHelper.parse(reader), map);
        } catch (Exception e) {
          Mantle.logger.error("Failed to load colors of {} from {}", namespace, resource.sourcePackId(), e);
        }
      }
    }
    colors = map;
  }

  @Nullable
  public static TextColor getOrNull(String key) {
    return colors.get(key);
  }

  public static TextColor getTextColor(String key) {
    return colors.getOrDefault(key, WHITE);
  }

  public static int getColor(String key) {
    return getTextColor(key).getValue();
  }
}
