package slimeknights.mantle.command.tags;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagFile;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.util.JsonHelper;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Contents of a tag, keeping the pack each entry came from */
public class TagData {
  /** Key for the entries removed from the lower packs, added by Fabric */
  private static final String REMOVE = "fabric:remove";

  /** Single entry with its pack */
  public record Entry(TagEntry entry, String source, boolean remove) {}

  private final List<Entry> entries = new ArrayList<>();
  private boolean replace = false;

  /** Merges the given files, from the lowest to the highest priority */
  public static TagData merge(List<Resource> resources, Identifier path) {
    TagData data = new TagData();
    for (Resource resource : resources) {
      try (Reader reader = resource.openAsReader()) {
        data.add(reader, resource.sourcePackId());
      } catch (Exception e) {
        Mantle.logger.error("Couldn't read tag list {} in data pack {}", path, resource.sourcePackId(), e);
      }
    }
    // it has all the entries, so it should not be merged again
    data.replace = true;
    return data;
  }

  /** Adds the contents of a file */
  public void add(Reader reader, String source) {
    TagFile file = JsonHelper.parse(TagFile.CODEC, reader);
    if (file.replace()) {
      entries.clear();
      replace = true;
    }
    file.entries().forEach(entry -> entries.add(new Entry(entry, source, false)));
    file.remove().forEach(entry -> entries.add(new Entry(entry, source, true)));
  }

  public List<Entry> entries() {
    return entries;
  }

  /** Removes all the entries, including those in the lower packs */
  public TagData clear() {
    entries.clear();
    replace = true;
    return this;
  }

  /** Adds or removes an entry, undoing the opposite. Returns the number of changes */
  public int modify(TagEntry entry, boolean remove) {
    String name = entry.toString();
    int changed = entries.removeIf(other -> other.remove != remove && name.equals(other.entry.toString())) ? 1 : 0;
    if (entries.stream().noneMatch(other -> other.remove == remove && name.equals(other.entry.toString()))) {
      entries.add(new Entry(entry, "", remove));
      changed++;
    }
    return changed;
  }

  /** Creates the JSON for this tag */
  public JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.addProperty("replace", replace);
    json.add("values", list(false));
    JsonArray removed = list(true);
    if (!removed.isEmpty()) {
      json.add(REMOVE, removed);
    }
    return json;
  }

  private JsonArray list(boolean remove) {
    return JsonHelper.serializeList(TagEntry.CODEC, entries.stream().filter(entry -> entry.remove == remove).map(Entry::entry).toList());
  }
}
