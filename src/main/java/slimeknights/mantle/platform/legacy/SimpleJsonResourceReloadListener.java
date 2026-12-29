package slimeknights.mantle.platform.legacy;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import slimeknights.mantle.platform.data.JsonReloadListener;

import java.util.Map;

/** Listener for the raw JSON of a folder */
public abstract class SimpleJsonResourceReloadListener extends JsonReloadListener {
  private final Gson gson;
  private final String folder;

  public SimpleJsonResourceReloadListener(Gson gson, String folder) {
    super(gson, folder);
    this.gson = gson;
    this.folder = folder;
  }

  /** Loads the files right now */
  public void load(ResourceManager manager) {
    apply(scan(manager, folder, gson), manager);
  }

  @Override
  protected final void apply(Map<Identifier,JsonElement> data, ResourceManager manager) {
    apply(data, manager, Profiler.get());
  }

  protected abstract void apply(Map<Identifier,JsonElement> data, ResourceManager manager, ProfilerFiller profiler);
}
