package slimeknights.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import slimeknights.mantle.registration.deferred.PotionDeferredRegister.PotionType;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.legacy.PotionUtils;
import slimeknights.tconstruct.fluids.fluids.PotionFluidType;
import slimeknights.tconstruct.fluids.item.PotionBucketItem;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.fluids.TinkerFluids;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.shared.TinkerEffects;
import slimeknights.tconstruct.shared.TinkerMaterials;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tools.data.ModifierIds;
import slimeknights.tconstruct.tools.data.material.MaterialIds;
import slimeknights.tconstruct.world.TinkerWorld;

/** Checks advancements, brewing and loot */
public class DataTests {
  private static AdvancementHolder advancement(GameTestHelper helper, Identifier id) {
    return Objects.requireNonNull(helper.getLevel().getServer().getAdvancements().get(id), () -> "Missing advancement " + id);
  }

  /** Checks if the player gets the advancement when it receives the item */
  private static void checkItem(GameTestHelper helper, ServerPlayer player, ItemStack stack, Identifier... ids) {
    player.getInventory().setItem(0, stack);
    CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
    for (Identifier id : ids) {
      helper.assertTrue(player.getAdvancements().getOrStartProgress(advancement(helper, id)).isDone(), "Did not get " + id + " with " + stack);
    }
  }

  @GameTest
  public void advancements(GameTestHelper helper) {
    long count = helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream().filter(a -> a.id().getNamespace().equals(TConstruct.MOD_ID)).count();
    helper.assertTrue(count == 50, "Expected 50 advancements, got " + count);
    ServerPlayer player = helper.makeMockServerPlayerInLevel();
    try {
      ItemStack pickaxe = TinkersTests.pickaxe(helper, MaterialIds.iron);
      Identifier modified = TConstruct.getResource("tools/modified");
      checkItem(helper, player, pickaxe, TConstruct.getResource("tools/tinker_tool"), Identifier.withDefaultNamespace("story/iron_tools"));
      helper.assertTrue(!player.getAdvancements().getOrStartProgress(advancement(helper, modified)).isDone(), "Got " + modified + " with no modifiers");
      ToolStack tool = ToolStack.from(pickaxe);
      tool.addModifier(ModifierIds.haste, 1);
      checkItem(helper, player, pickaxe, modified);
      checkItem(helper, player, new ItemStack(TinkerTables.craftingStation), Identifier.withDefaultNamespace("story/root"));
    } finally {
      helper.getLevel().getServer().getPlayerList().remove(player);
    }
    helper.succeed();
  }

  private static ItemStack brew(GameTestHelper helper, ItemStack bottle, Item reagent) {
    return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.BREWING, new BrewingInput(bottle, new ItemStack(reagent)), helper.getLevel())
      .map(recipe -> recipe.value().assemble(new BrewingInput(bottle, new ItemStack(reagent)))).orElse(ItemStack.EMPTY);
  }

  private static void checkPotion(GameTestHelper helper, ItemStack stack, Item item, Potion potion) {
    PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    helper.assertTrue(stack.is(item) && contents.potion().filter(p -> p.value() == potion).isPresent(), "Wrong result " + stack + " " + contents);
  }

  @GameTest
  public void brewing(GameTestHelper helper) {
    ItemStack stack = brew(helper, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD), TinkerWorld.congealedSlime.get(SlimeType.EARTH).asItem());
    checkPotion(helper, stack, Items.POTION, TinkerEffects.experiencedPotion.get(PotionType.NORMAL));
    stack = brew(helper, stack, Items.REDSTONE);
    checkPotion(helper, stack, Items.POTION, TinkerEffects.experiencedPotion.get(PotionType.LONG));
    stack = brew(helper, stack, Items.GUNPOWDER);
    checkPotion(helper, stack, Items.SPLASH_POTION, TinkerEffects.experiencedPotion.get(PotionType.LONG));
    stack = brew(helper, stack, Items.DRAGON_BREATH);
    checkPotion(helper, stack, Items.LINGERING_POTION, TinkerEffects.experiencedPotion.get(PotionType.LONG));
    for (SlimeType slime : SlimeType.values()) {
      stack = brew(helper, new ItemStack(Items.GLASS_BOTTLE), TinkerWorld.congealedSlime.get(slime).asItem());
      helper.assertTrue(stack.is(TinkerFluids.slimeBottle.get(slime)), "Wrong bottle for " + slime + ": " + stack);
    }
    stack = brew(helper, new ItemStack(Items.GLASS_BOTTLE), Items.GUNPOWDER);
    helper.assertTrue(stack.is(TinkerFluids.splashBottle.get()), "Wrong splash bottle " + stack);
    stack = brew(helper, stack, Items.DRAGON_BREATH);
    helper.assertTrue(stack.is(TinkerFluids.lingeringBottle.get()), "Wrong lingering bottle " + stack);
    helper.succeed();
  }

  @GameTest
  public void potionFluid(GameTestHelper helper) {
    // the potion must survive going from the fluid to an item and back
    ItemStack bucket = PotionFluidType.potionBucket(Potions.SWIFTNESS.value());
    checkPotion(helper, bucket, TinkerFluids.potion.asItem(), Potions.SWIFTNESS.value());
    FluidStack fluid = new PotionBucketItem.PotionBucketWrapper(bucket).getFluid();
    helper.assertTrue(PotionUtils.getPotion(fluid.getTag()) == Potions.SWIFTNESS, "Wrong fluid " + fluid.getTag());
    checkPotion(helper, fluid.getFluid().getFluidType().getBucket(fluid), TinkerFluids.potion.asItem(), Potions.SWIFTNESS.value());
    // no potion at all must not crash
    new ItemStack(TinkerFluids.potion).getHoverName();
    new FluidStack(TinkerFluids.potion.get(), 50).getDisplayName();
    helper.succeed();
  }

  @GameTest
  public void chestLoot(GameTestHelper helper) {
    LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
    List<String> missing = new ArrayList<>();
    for (String name : new String[] {"abandoned_mineshaft", "bastion_other", "bastion_treasure", "buried_treasure", "end_city_treasure", "igloo_chest", "nether_bridge", "pillager_outpost", "ruined_portal", "shipwreck_treasure", "simple_dungeon", "spawn_bonus_chest", "woodland_mansion"}) {
      LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/" + name)));
      boolean found = false;
      for (int i = 0; i < 1000 && !found; i++) {
        for (ItemStack stack : table.getRandomItems(params)) {
          if (stack.typeHolder().unwrapKey().orElseThrow().identifier().getNamespace().equals(TConstruct.MOD_ID)) {
            helper.assertTrue(!stack.is(TinkerTags.Items.MULTIPART_TOOL) || !ToolStack.from(stack).getMaterials().isEmpty(), "Tool with no materials " + stack);
            found = true;
          }
        }
      }
      if (!found) {
        missing.add(name);
      }
    }
    helper.assertTrue(missing.isEmpty(), "No loot from the mod in " + missing);
    helper.succeed();
  }

  @GameTest
  public void mobLoot(GameTestHelper helper) {
    LivingEntity skeleton = helper.spawn(EntityTypes.WITHER_SKELETON, 1, 2, 1);
    LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.THIS_ENTITY, skeleton)
      .withParameter(LootContextParams.DAMAGE_SOURCE, helper.getLevel().damageSources().generic()).create(LootContextParamSets.ENTITY);
    LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(skeleton.getLootTable().orElseThrow());
    int bones = 0;
    for (int i = 0; i < 100; i++) {
      for (ItemStack stack : table.getRandomItems(params)) {
        helper.assertTrue(!stack.is(Items.BONE), "Bone was not replaced");
        if (stack.is(TinkerMaterials.necroticBone.get())) {
          bones += stack.getCount();
        }
      }
    }
    helper.assertTrue(bones > 0, "No necrotic bones");
    helper.succeed();
  }

  @GameTest
  public void oreLoot(GameTestHelper helper) {
    ItemStack pickaxe = TinkersTests.pickaxe(helper, MaterialIds.iron);
    ToolStack.from(pickaxe).addModifier(ModifierIds.lustrous, 1);
    LootParams.Builder params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, pickaxe);
    List<ItemStack> drops = Blocks.IRON_ORE.defaultBlockState().getDrops(params);
    helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(Items.RAW_IRON)) && drops.stream().anyMatch(stack -> stack.is(Items.IRON_NUGGET)), "Expected raw iron and nuggets, got " + drops);
    helper.succeed();
  }
}
