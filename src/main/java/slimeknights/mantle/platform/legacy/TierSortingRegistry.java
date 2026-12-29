package slimeknights.mantle.platform.legacy;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Names and order of the mining tiers */
public class TierSortingRegistry {
  private static final BiMap<Identifier,Tier> NAMES = HashBiMap.create();
  private static final List<Tier> SORTED = new ArrayList<>();
  static {
    for (Tiers tier : Tiers.values()) {
      NAMES.put(Identifier.withDefaultNamespace(tier.name().toLowerCase(Locale.ROOT)), tier);
      SORTED.add(tier);
    }
  }
  private TierSortingRegistry() {}

  /** Adds a tier after the given one */
  public static synchronized Tier registerTier(Tier tier, Identifier name, Tier after) {
    if (NAMES.putIfAbsent(name, tier) != null) {
      throw new IllegalArgumentException("Duplicate tier " + name);
    }
    SORTED.add(SORTED.indexOf(after) + 1, tier);
    return tier;
  }

  public static List<Tier> getSortedTiers() {
    return Collections.unmodifiableList(SORTED);
  }

  @Nullable
  public static Tier byName(Identifier name) {
    return NAMES.get(name);
  }

  @Nullable
  public static Identifier getName(Tier tier) {
    return NAMES.inverse().get(tier);
  }

  public static boolean isCorrectTierForDrops(Tier tier, BlockState state) {
    return !state.is(tier.getIncorrectBlocksForDrops());
  }
}
