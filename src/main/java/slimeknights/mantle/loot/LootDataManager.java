package slimeknights.mantle.loot;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.platform.data.ContextReloadListener;
import slimeknights.mantle.util.JsonHelper;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Handles additions to loot tables from other mods and vanilla using datapacks.
 * Injectors add entries to an existing pool, while modifiers change the loot after it is generated.
 */
public class LootDataManager {
  /** Datapack folder for adding entries to pools */
  public static final String INJECTOR_FOLDER = "mantle/loot_injectors";
  /** Datapack folder for changing the generated loot */
  public static final String MODIFIER_FOLDER = "mantle/loot_modifiers";

  /** Data loaded in the last reload. Replaced as a whole as tables may be loading in other threads */
  private static volatile Data data = new Data(Map.of(), Map.of());

  private LootDataManager() {}

  /** Registers the loot events */
  public static void init() {
    LootTableEvents.MODIFY.register((key, table, source, registries) -> {
      List<Pool> pools = data.injections.get(key.identifier());
      if (pools != null) {
        inject(key, table, pools, registries);
      }
    });
  }

  /** Called before the loot tables start loading */
  public static void beforeLoad(ResourceManager manager) {
    Map<Identifier,List<Pool>> injections = new HashMap<>();
    read(manager, INJECTOR_FOLDER).forEach((id, json) -> {
      List<Pool> pools = injections.computeIfAbsent(JsonHelper.getResourceLocation(json, "name"), name -> new ArrayList<>());
      for (JsonElement element : json.getAsJsonArray("pools")) {
        JsonObject pool = element.getAsJsonObject();
        pools.add(new Pool(id, pool.get("pool").getAsInt(), pool.get("entries")));
      }
    });
    data = new Data(injections, read(manager, MODIFIER_FOLDER));
    Mantle.logger.info("Loaded loot injections for {} tables and {} loot modifiers", injections.size(), data.modifiers.size());
  }

  /** Reads all objects from the given folder, skipping those with failed conditions */
  private static Map<Identifier,JsonObject> read(ResourceManager manager, String folder) {
    Map<Identifier,JsonObject> map = new LinkedHashMap<>();
    FileToIdConverter converter = FileToIdConverter.json(folder);
    for (Map.Entry<Identifier,Resource> entry : converter.listMatchingResources(manager).entrySet()) {
      Identifier id = converter.fileToId(entry.getKey());
      try (Reader reader = entry.getValue().openAsReader()) {
        JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
        if (JsonHelper.processConditions(json, "conditions", ContextReloadListener.CURRENT_CONTEXT)) {
          map.put(id, json);
        }
      } catch (Exception e) {
        Mantle.logger.error("Failed to read {} from {}", id, folder, e);
      }
    }
    return map;
  }

  /** Adds the entries to the table */
  private static void inject(ResourceKey<LootTable> key, LootTable.Builder table, List<Pool> pools, HolderLookup.Provider registries) {
    RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
    Map<Integer,List<LootPoolEntryContainer>> entries = new HashMap<>();
    for (Pool pool : pools) {
      LootPoolEntries.CODEC.listOf().parse(ops, pool.entries)
        .resultOrPartial(error -> Mantle.logger.error("Failed to parse loot injection {}: {}", pool.id, error))
        .ifPresent(list -> entries.computeIfAbsent(pool.index, i -> new ArrayList<>()).addAll(list));
    }
    int[] index = {0};
    table.modifyPools(builder -> {
      List<LootPoolEntryContainer> list = entries.remove(index[0]++);
      if (list != null) {
        builder.add(list);
      }
    });
    if (!entries.isEmpty()) {
      Mantle.logger.warn("Failed to inject loot into {}, missing pools {}", key.identifier(), entries.keySet());
    }
  }

  /** Replaces items in the generated loot */
  public static void replaceLoot(Holder<LootTable> table, LootContext context, List<ItemStack> loot) {
    for (Modifier modifier : data.getModifiers(context)) {
      if (modifier.replacement.isPresent() && modifier.matches(table, context)) {
        for (int i = 0; i < loot.size(); i++) {
          ItemStack stack = loot.get(i);
          if (modifier.original.isPresent() && modifier.original.get().test(stack)) {
            int count = stack.getCount();
            List<ItemStack> generated = new ArrayList<>(1);
            generate(modifier.replacement.get(), context, generated);
            if (!generated.isEmpty()) {
              loot.set(i, generated.getFirst().copyWithCount(generated.getFirst().getCount() * count));
            }
          }
        }
      }
    }
  }

  /** Adds items to the generated loot */
  public static void addLoot(Holder<LootTable> table, LootContext context, List<ItemStack> loot) {
    for (Modifier modifier : data.getModifiers(context)) {
      if (modifier.entry.isPresent() && modifier.matches(table, context) && (modifier.unlessContains.isEmpty() || loot.stream().noneMatch(stack -> stack.is(modifier.unlessContains.get())))) {
        generate(modifier.entry.get(), context, loot);
      }
    }
  }

  /** Generates the loot from the entry */
  private static void generate(LootPoolEntryContainer entry, LootContext context, List<ItemStack> loot) {
    entry.expand(context, generator -> generator.createItemStack(stack -> {
      if (!stack.isEmpty()) {
        loot.add(stack);
      }
    }, context));
  }

  /** Entries to add to a pool, parsed when the table loads */
  private record Pool(Identifier id, int index, JsonElement entries) {}

  /** Change to do in the generated loot */
  private record Modifier(Optional<Identifier> table, Optional<Holder<LootItemCondition>> condition, Optional<LootPoolEntryContainer> entry, Optional<TagKey<Item>> unlessContains, Optional<Ingredient> original, Optional<LootPoolEntryContainer> replacement) {
    private static final Codec<Modifier> CODEC = RecordCodecBuilder.create(instance -> instance.group(
      Identifier.CODEC.optionalFieldOf("loot_table").forGetter(Modifier::table),
      LootItemCondition.CODEC.optionalFieldOf("condition").forGetter(Modifier::condition),
      LootPoolEntries.CODEC.optionalFieldOf("entry").forGetter(Modifier::entry),
      TagKey.hashedCodec(Registries.ITEM).optionalFieldOf("unless_contains").forGetter(Modifier::unlessContains),
      Ingredient.CODEC.optionalFieldOf("original").forGetter(Modifier::original),
      LootPoolEntries.CODEC.optionalFieldOf("replacement").forGetter(Modifier::replacement)
    ).apply(instance, Modifier::new));

    /** Checks if this runs for the given loot */
    private boolean matches(Holder<LootTable> table, LootContext context) {
      return (this.table.isEmpty() || table.unwrapKey().filter(key -> key.identifier().equals(this.table.get())).isPresent())
        && (condition.isEmpty() || condition.get().value().test(context));
    }
  }

  /** Data from a single reload */
  private static class Data {
    private final Map<Identifier,List<Pool>> injections;
    private final Map<Identifier,JsonObject> modifiers;
    /** Modifiers need all registries, so they are parsed on first use */
    private List<Modifier> parsed;

    private Data(Map<Identifier,List<Pool>> injections, Map<Identifier,JsonObject> modifiers) {
      this.injections = injections;
      this.modifiers = modifiers;
    }

    private synchronized List<Modifier> getModifiers(LootContext context) {
      if (parsed == null) {
        RegistryOps<JsonElement> ops = context.getLevel().getServer().reloadableRegistries().lookup().createSerializationContext(JsonOps.INSTANCE);
        List<Modifier> list = new ArrayList<>();
        modifiers.forEach((id, json) -> Modifier.CODEC.parse(ops, json)
          .resultOrPartial(error -> Mantle.logger.error("Failed to parse loot modifier {}: {}", id, error))
          .ifPresent(list::add));
        parsed = List.copyOf(list);
      }
      return parsed;
    }
  }
}
