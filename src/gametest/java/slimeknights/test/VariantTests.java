package slimeknights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Places the blocks which change with the block or material they are made of, as a player, and takes them back */
final class VariantTests {
  private VariantTests() {}

  static void run(ClientGameTestContext context, TestSingleplayerContext game) {
    List<List<ItemStack>> rows = new ArrayList<>();
    context.runOnClient(client -> {
      Map<Object,List<ItemStack>> kinds = new LinkedHashMap<>();
      for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
        var key = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
        if (key == null || !key.toString().equals("tconstruct:tables")) continue;
        for (ItemStack stack : tab.getDisplayItems()) kinds.computeIfAbsent(stack.getItem(), k -> new ArrayList<>()).add(stack.copy());
      }
      rows.addAll(kinds.values());
    });
    int[] start = new int[3];
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
      player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
      BlockPos origin = player.blockPosition().offset(60, 0, 60);
      start[0] = origin.getX(); start[1] = origin.getY(); start[2] = origin.getZ();
      for (int row = 0; row < rows.size(); row++) {
        List<ItemStack> stacks = rows.get(row);
        for (int i = 0; i < Math.min(16, stacks.size()); i++) {
          BlockPos pos = origin.offset(i * 2, 0, row * 2);
          level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
          level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
          player.teleportTo(pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 2.5);
          player.setYRot(180);
          player.setItemInHand(InteractionHand.MAIN_HAND, stacks.get(i).copy());
          player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, 0.5, 0), Direction.UP, pos.below(), false)));
          ItemStack back = level.getBlockState(pos).getCloneItemStack(level, pos, true);
          boolean same = ItemStack.isSameItemSameComponents(back, stacks.get(i));
          ItemStack pick = new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE);
          List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), player, pick);
          boolean dropped = drops.size() == 1 && ItemStack.isSameItemSameComponents(drops.getFirst(), stacks.get(i));
          EverythingTests.result("variantes rotas con pico", stacks.get(i).getItem() + " " + i, dropped ? null : "puse " + stacks.get(i).getComponentsPatch() + " y solto " + drops + (drops.isEmpty() ? "" : drops.getFirst().getComponentsPatch()));
          EverythingTests.result("variantes puestas en el mundo", stacks.get(i).getItem() + " " + i, same ? null : "puse " + stacks.get(i).getComponentsPatch() + " y quedo " + back + back.getComponentsPatch());
        }
      }
      player.getInventory().clearContent();
      player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
      player.teleportTo(level, origin.getX() + 9, origin.getY() + 6, origin.getZ() + 12, java.util.Set.of(), 180, 35, true);
    });
    context.waitTicks(60);
    for (int row = 0; row < rows.size(); row += 3) {
      int at = row;
      game.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().teleportTo(server.overworld(), start[0] + 8, start[1] + 3.2, start[2] + at * 2 + 10.5, java.util.Set.of(), 180, 32, true));
      context.waitTicks(20);
      context.takeScreenshot("variantes_" + row);
    }
    EverythingTests.finish();
  }

  /** Every recipe of the furnaces, stonecutter and brewing stand, and every block which takes the texture of what it is made of, with each possible block */
  static void recipes(TestSingleplayerContext game) {
    game.getServer().runOnServer(server -> {
      ServerLevel level = server.overworld();
      for (var holder : server.getRecipeManager().getRecipes()) {
        var id = holder.id().identifier();
        if (!id.getNamespace().equals("tconstruct")) continue;
        String name = id.getPath();
        try {
          if (holder.value() instanceof net.minecraft.world.item.crafting.SingleItemRecipe recipe) {
            var items = recipe.input().items().toList();
            String error = items.isEmpty() ? "sin ingrediente" : null;
            for (var item : items) {
              var input = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(item));
              if (!recipe.matches(input, level) || recipe.assemble(input).isEmpty()) error = "no sale con " + item;
            }
            EverythingTests.result("recetas de " + recipe.getType(), name, error);
          } else if (holder.value() instanceof net.minecraft.world.item.crafting.BrewingRecipe recipe) {
            String error = null;
            int found = 0;
            for (var bottle : List.of(net.minecraft.world.item.Items.GLASS_BOTTLE, slimeknights.tconstruct.fluids.TinkerFluids.splashBottle.get(), net.minecraft.world.item.Items.POTION, net.minecraft.world.item.Items.SPLASH_POTION, net.minecraft.world.item.Items.LINGERING_POTION)) {
              for (var potion : BuiltInRegistries.POTION.listElements().toList()) {
                ItemStack in = bottle == net.minecraft.world.item.Items.GLASS_BOTTLE || bottle == slimeknights.tconstruct.fluids.TinkerFluids.splashBottle.get() ? new ItemStack(bottle) : net.minecraft.world.item.alchemy.PotionContents.createItemStack(bottle, potion);
                for (var reagent : BuiltInRegistries.ITEM) {
                  if (found > 0) break;
                  var input = new net.minecraft.world.item.crafting.BrewingInput(in, new ItemStack(reagent));
                  if (recipe.matches(input, level)) {
                    found++;
                    ItemStack made = recipe.assemble(input);
                    if (made.isEmpty()) error = "sin resultado con " + reagent;
                    // in a real brewing stand
                    BlockPos at = server.getPlayerList().getPlayers().getFirst().blockPosition().above(3);
                    level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(at, Blocks.BREWING_STAND.defaultBlockState());
                    var stand = (net.minecraft.world.level.block.entity.BrewingStandBlockEntity)level.getBlockEntity(at);
                    if (!stand.canPlaceItem(0, in)) error = "el alambique no acepta " + in;
                    if (!stand.canPlaceItem(3, input.reagent())) error = "el alambique no acepta " + reagent;
                    stand.setItem(0, in.copy());
                    stand.setItem(3, input.reagent().copy());
                    stand.setItem(4, new ItemStack(net.minecraft.world.item.Items.BLAZE_POWDER));
                    for (int tick = 0; tick < 410; tick++) net.minecraft.world.level.block.entity.BrewingStandBlockEntity.serverTick(level, at, level.getBlockState(at), stand);
                    if (!ItemStack.isSameItemSameComponents(stand.getItem(0), made)) error = "el alambique dio " + stand.getItem(0) + " y no " + made;
                  }
                }
              }
            }
            EverythingTests.result("recetas del alambique", name, found == 0 ? "ningun ingrediente sirve" : error);
          } else if (holder.value() instanceof slimeknights.mantle.recipe.crafting.retextured.ShapedRetexturedRecipe recipe) {
            var info = recipe.placementInfo();
            for (var texture : recipe.getTexture().items().toList()) {
              List<ItemStack> grid = new ArrayList<>();
              for (int index : info.slotsToIngredientIndex()) {
                var ingredient = index < 0 ? null : info.ingredients().get(index);
                grid.add(ingredient == null ? ItemStack.EMPTY : ingredient.equals(recipe.getTexture()) ? new ItemStack(texture) : new ItemStack(ingredient.items().findFirst().orElseThrow()));
              }
              while (grid.size() % recipe.getWidth() != 0) grid.add(ItemStack.EMPTY);
              var input = net.minecraft.world.item.crafting.CraftingInput.of(recipe.getWidth(), grid.size() / recipe.getWidth(), grid);
              ItemStack result = recipe.matches(input, level) ? recipe.assemble(input) : ItemStack.EMPTY;
              var got = slimeknights.mantle.util.RetexturedHelper.getTexture(result);
              var expected = net.minecraft.world.level.block.Block.byItem(texture.value());
              boolean fine = !result.isEmpty() && (got == expected || expected == Blocks.AIR || result.is(texture));
              EverythingTests.result("mesas, yunques y ladrillos segun su material", name + " " + texture.unwrapKey().get().identifier(), fine ? null : "salio " + result + " con " + got);
            }
          }
        } catch (Throwable e) {
          EverythingTests.result("recetas", name, e.toString());
        }
      }
    });
    EverythingTests.finish();
  }
}
