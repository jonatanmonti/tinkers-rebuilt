package slimeknights.mantle.platform.data;

import slimeknights.mantle.data.loadable.field.ContextKey;
import slimeknights.mantle.util.typed.TypedMapBuilder;
import net.minecraft.util.Unit;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import java.util.ArrayList;
import javax.annotation.Nullable;
import lombok.Getter;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import slimeknights.mantle.platform.conditions.ICondition.IContext;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Datapack listener which knows the registries and tags being loaded */
public abstract class ContextReloadListener<T> implements PreparableReloadListener {
  /** Registries of the datapacks being loaded, or of the last ones loaded */
  @Getter
  @Nullable
  private static volatile HolderLookup.Provider currentRegistries;
  /** Context for the datapacks being loaded */
  public static final IContext CURRENT_CONTEXT = new IContext() {
    @Override
    public <R> Collection<Holder<R>> getTag(TagKey<R> key) {
      HolderLookup.Provider registries = currentRegistries;
      return registries == null ? List.of() : new LookupContext(registries).getTag(key);
    }
  };

  private HolderLookup.Provider registries;

  @Override
  public final CompletableFuture<Void> reload(SharedState state, Executor prepareExecutor, PreparationBarrier barrier, Executor applyExecutor) {
    ResourceManager manager = state.resourceManager();
    HolderLookup.Provider lookup = state.get(ResourceLoader.REGISTRY_LOOKUP_KEY);
    return CompletableFuture.supplyAsync(() -> prepare(manager), prepareExecutor)
      .thenCompose(barrier::wait)
      .thenAcceptAsync(data -> {
        registries = lookup;
        currentRegistries = lookup;
        defer(manager, () -> apply(data, manager));
      }, applyExecutor);
  }

  protected abstract T prepare(ResourceManager manager);

  protected abstract void apply(T data, ResourceManager manager);

  /** Gets the registries of the datapack being loaded */
  protected HolderLookup.Provider getRegistryLookup() {
    if (registries == null) {
      throw new IllegalStateException("Registries are only available while loading");
    }
    return registries;
  }

  /** Gets the context to evaluate conditions */
  protected IContext getContext() {
    return new LookupContext(getRegistryLookup());
  }

  /** Work waiting for the item components and tags, which the game only fills after all listeners run */
  private static final List<Deferred> DEFERRED = new ArrayList<>();
  private record Deferred(ResourceManager manager, Runnable task) {}

  /** Runs the task once the components and tags of the datapacks being loaded are usable */
  private static void defer(ResourceManager manager, Runnable task) {
    synchronized (DEFERRED) {
      // anything from another manager is a reload that failed
      DEFERRED.removeIf(deferred -> deferred.manager != manager);
      DEFERRED.add(new Deferred(manager, task));
    }
  }

  /** Called when item components and tags are filled */
  public static void runDeferred() {
    List<Deferred> tasks;
    synchronized (DEFERRED) {
      tasks = List.copyOf(DEFERRED);
      DEFERRED.clear();
    }
    tasks.forEach(deferred -> deferred.task.run());
  }

  /** Context for our loadables to read values from the registries, such as ingredients */
  public static TypedMapBuilder contextBuilder() {
    HolderLookup.Provider lookup = currentRegistries;
    return lookup == null ? TypedMapBuilder.builder() : ContextKey.lookupContext(lookup);
  }

  /** Adds a listener for datapacks */
  public static void register(Identifier id, PreparableReloadListener listener) {
    PreparableReloadListener registered = listener;
    if (listener instanceof ResourceManagerReloadListener simple) {
      registered = (state, prepareExecutor, barrier, applyExecutor) -> {
        ResourceManager manager = state.resourceManager();
        return barrier.wait(Unit.INSTANCE).thenRunAsync(() -> defer(manager, () -> simple.onResourceManagerReload(manager)), applyExecutor);
      };
    }
    ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(id, registered);
  }

  /** Tags from a registry lookup */
  public record LookupContext(HolderLookup.Provider registries) implements IContext {
    @Override
    public <R> Collection<Holder<R>> getTag(TagKey<R> key) {
      Optional<? extends HolderLookup.RegistryLookup<R>> registry = registries.lookup(key.registry());
      return registry.flatMap(lookup -> lookup.get(key)).map(set -> (Collection<Holder<R>>) set.stream().toList()).orElse(List.of());
    }
  }
}
