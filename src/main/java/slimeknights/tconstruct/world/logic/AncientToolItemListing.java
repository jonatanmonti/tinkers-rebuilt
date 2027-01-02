package slimeknights.tconstruct.world.logic;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.common.config.Config;
import slimeknights.tconstruct.library.materials.RandomMaterial;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.IModifiable;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

import javax.annotation.Nullable;
import java.util.Optional;

/** Trade selling a random ancient tool */
public class AncientToolItemListing {
  private AncientToolItemListing() {}

  /** Checks if one of the rare trades should be ours, out of the given number of rare trades in the game */
  public static boolean shouldOffer(RandomSource random, int rareTrades) {
    int weight = Config.COMMON.wandererAncientToolWeight.get();
    return weight > 0 && random.nextInt(weight + rareTrades) < weight;
  }

  /** Creates the offer, null if there are no tools to sell */
  @Nullable
  public static MerchantOffer getOffer(RandomSource random) {
    // step 1: select ancient tool
    Optional<Holder<Item>> selected = BuiltInRegistries.ITEM.get(TinkerTags.Items.TRADER_TOOLS).flatMap(t -> t.getRandomElement(random));
    if (selected.isPresent() && selected.get().value() instanceof IModifiable toolItem) {
      // step 2: select materials
      ToolStack tool = ToolBuildHandler.buildToolRandomMaterials(toolItem, RandomMaterial.ancient(), random);
      // step 3: calculate cost based on tier
      float tier = 0;
      MaterialNBT materials = tool.getMaterials();
      if (materials.isEmpty()) {
        // if no materials, just choose a baseline tier of 2
        tier = 2;
      } else {
        for (MaterialVariant material : materials) {
          tier += material.get().getTier();
        }
        tier /= materials.size();
      }
      // formula is a cost of 6-8 emeralds per tier, meaning cost ranges from 6 (min tier 1) to 32 (max tier 4)
      int cost = Math.max(1, Math.round(tier * 6) + random.nextInt(Math.round(2 * tier) + 1));
      return new MerchantOffer(new ItemCost(Items.EMERALD, cost), tool.createStack(), 1, 15, 1);
    }
    return null;
  }
}
