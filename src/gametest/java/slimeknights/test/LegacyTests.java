package slimeknights.test;

import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.legacy.EmptyIngredient;
import slimeknights.mantle.platform.legacy.FluidIngredient;
import slimeknights.mantle.platform.legacy.IngredientLoadable;
import slimeknights.mantle.platform.legacy.LazyOptional;
import slimeknights.mantle.platform.legacy.SizedIngredient;

/** Checks the pieces kept for the 1.20 code */
public class LegacyTests {
  @GameTest
  public void ingredients(GameTestHelper helper) {
    helper.assertTrue(EmptyIngredient.isEmpty(IngredientLoadable.ALLOW_EMPTY.convert(JsonParser.parseString("[]"), "test")), "Array should be the empty ingredient");
    helper.assertTrue(EmptyIngredient.INGREDIENT.test(ItemStack.EMPTY), "Empty ingredient should match empty");
    helper.assertTrue(!EmptyIngredient.INGREDIENT.test(new ItemStack(Items.STONE)), "Empty ingredient should not match stone");
    SizedIngredient sized = SizedIngredient.fromItems(3, Items.STONE);
    helper.assertTrue(!sized.test(new ItemStack(Items.STONE, 2)), "Two should not be enough");
    helper.assertTrue(sized.test(new ItemStack(Items.STONE, 3)), "Three should be enough");
    helper.succeed();
  }

  @GameTest
  public void fluidIngredients(GameTestHelper helper) {
    FluidIngredient water = FluidIngredient.LOADABLE.convert(JsonParser.parseString("{\"fluid\":\"minecraft:water\",\"amount\":250}"), "test");
    helper.assertTrue(water.test(new FluidStack(Fluids.WATER, 250)), "Water should match");
    helper.assertTrue(!water.test(new FluidStack(Fluids.WATER, 100)), "Too little water should not match");
    helper.assertTrue(!water.test(new FluidStack(Fluids.LAVA, 250)), "Lava should not match");
    helper.succeed();
  }

  @GameTest
  public void lazyOptionalInvalidates(GameTestHelper helper) {
    LazyOptional<String> optional = LazyOptional.of(() -> "value");
    boolean[] called = {false};
    optional.addListener(o -> called[0] = true);
    helper.assertTrue("value".equals(optional.orElse(null)), "Should have a value");
    optional.invalidate();
    helper.assertTrue(called[0] && !optional.isPresent(), "Should be gone");
    helper.succeed();
  }
}
