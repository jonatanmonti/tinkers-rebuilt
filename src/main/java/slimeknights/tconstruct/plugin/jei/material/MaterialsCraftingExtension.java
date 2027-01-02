package slimeknights.tconstruct.plugin.jei.material;

import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import com.google.common.collect.Streams;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import slimeknights.mantle.plugin.jei.CraftingExtension;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import slimeknights.mantle.plugin.jei.MantleJEIConstants;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.recipe.material.MaterialsCraftingTableRecipe;
import slimeknights.tconstruct.library.tools.item.IModifiableDisplay;
import slimeknights.tconstruct.library.tools.nbt.MaterialIdNBT;
import slimeknights.tconstruct.plugin.jei.util.CategoryUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Common logic for {@link ShapedMaterialsExtension} and {@link ShapelessMaterialsRecipe} */
public class MaterialsCraftingExtension<T extends CraftingRecipe & MaterialsCraftingTableRecipe> implements CraftingExtension {
  private static final String RESULT_SLOT = "result";

  protected final T recipe;
  private final ItemStack plainResult;
  private final List<ItemStack> result;
  /** List of slot indices matching the first part to link to the output */
  @Nullable
  private final int[] outputLink;
  /** List of slot indices matching each part */
  private final List<int[]> partSlots;

  public MaterialsCraftingExtension(T recipe) {
    this.recipe = recipe;
    this.plainResult = getPlainResult(recipe);

    // if we have just the one part, set the output to match its material
    if (recipe.getPartCount() == 1) {
      Ingredient firstPart = recipe.getParts().get(0);
      this.result = Arrays.stream(firstPart.getItems()).map(variant -> {
        ItemStack stack = plainResult.copy();
        recipe.setMaterial(stack, MaterialRecipeCache.getMaterial(variant));
        return stack;
      }).toList();
      this.outputLink = getMaterialSlots(recipe, firstPart);
      this.partSlots = List.of();
      // otherwise, use a display material. allow display tool part if it has just 1 material
    } else {
      // just set a display tool, it should never be seen
      this.result = List.of(IModifiableDisplay.getDisplayStack(plainResult));
      this.outputLink = null;
      this.partSlots = recipe.getParts().stream().map(part -> getMaterialSlots(recipe, part)).toList();
    }
  }


  /** Gets the material slots for the given recipe from {@link CraftingRecipe#getIngredients()} */
  protected int[] getMaterialSlots(T recipe, Ingredient firstPart) {
    return new int[] {0};
  }


  /** Gets the result without any material */
  public static ItemStack getPlainResult(CraftingRecipe recipe) {
    if (recipe instanceof ShapedRecipe shaped) {
      return shaped.result.create();
    }
    if (recipe instanceof ShapelessRecipe shapeless) {
      return shapeless.result.create();
    }
    return ItemStack.EMPTY;
  }

  /** Gets the ingredients of the recipe in the order of the grid, with nulls in the blank spots */
  public static List<Ingredient> getIngredients(CraftingRecipe recipe) {
    if (recipe instanceof ShapedRecipe shaped) {
      return shaped.getIngredients().stream().map(ingredient -> ingredient.orElse(null)).toList();
    }
    return recipe instanceof ShapelessRecipe shapeless ? shapeless.ingredients : recipe.placementInfo().ingredients();
  }

  /** Gets the list of items for each slot */
  private static List<List<ItemStack>> getInputs(CraftingRecipe recipe) {
    // using Collectors.toList to ensure we can mutate the list
    return getIngredients(recipe).stream().map(ingredient -> ingredient == null ? List.<ItemStack>of() : List.of(ingredient.getItems())).collect(Collectors.toList());
  }

  /** Sets the recipe in the builder */
  @Deprecated
  public static void setRecipe(CraftingExtension self, IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, CraftingRecipe recipe, List<ItemStack> result, ItemStack plainResult, @Nullable int[] materialSlots) {
    setRecipe(self, builder, craftingGridHelper, getInputs(recipe), result, plainResult, materialSlots);
  }

  /** Sets the recipe in the builder */
  public static void setRecipe(CraftingExtension self, IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, List<List<ItemStack>> inputStacks, List<ItemStack> result, ItemStack plainResult, @Nullable int[] materialSlots) {
    builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(plainResult);

    // shapeless needs its width and height set, but we also want to recover those sizes, so calculate it locally
    int width = self.getWidth();
    int height = self.getHeight();
    if (width <= 0 || height <= 0) {
      width = height = CategoryUtil.getShapelessSize(inputStacks.size());
      builder.setShapeless();
    }
    List<IRecipeSlotBuilder> inputs = craftingGridHelper.createAndSetInputs(builder, inputStacks, width, height);
    IRecipeSlotBuilder output = craftingGridHelper.createAndSetOutputs(builder, result).setSlotName(RESULT_SLOT);
    if (inputs.size() != 9) {
      TConstruct.LOG.error("Failed to create focus link for {} as the layout {} is not 3x3", plainResult, builder.getClass().getName());
    } else if (materialSlots != null) {
      // apply focus links
      int fWidth = width;
      int fHeight = height;
      builder.createFocusLink(Streams.concat(
        Stream.of(output),
        Arrays.stream(materialSlots).mapToObj(i -> inputs.get(MantleJEIConstants.getCraftingIndex(i, fWidth, fHeight)))
      ).toArray(IRecipeSlotBuilder[]::new));
    }
  }

  @Override
  public void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper craftingGridHelper, IFocusGroup focuses) {
    List<List<ItemStack>> inputs = getInputs(recipe);

    // if we have a focused tool, use it to filter the inputs to match
    // we just assume the first 9 slots are inputs to avoid needing to make a new list
    ItemStack focus = CategoryUtil.getResultItemFocus(focuses);
    // if we have an output focus, set the input slots to match
    if (!focus.isEmpty()) {
      MaterialIdNBT materials = MaterialIdNBT.from(focus);
      // loop through finding all overrides to display, but skip any that are not present on the too
      int partCount = partSlots.size();
      for (int i = 0; i < partCount; i++) {
        // find all inputs matching the material
        MaterialVariantId material = materials.getMaterial(i);
        List<ItemStack> matchingStacks = Arrays.stream(recipe.getParts().get(i).getItems())
          .filter(stack -> material.matchesVariant(MaterialRecipeCache.getMaterial(stack)))
          .toList();
        // if filtered to empty, just display the original stacks
        // this happens if the focus has materials that are not in this recipe
        if (!matchingStacks.isEmpty()) {
          for (int slot : partSlots.get(i)) {
            inputs.set(slot, matchingStacks);
          }
        }
      }
    }
    setRecipe(this, builder, craftingGridHelper, inputs, result, plainResult, outputLink);
  }

  @Override
  public void onDisplayedIngredientsUpdate(List<IRecipeSlotDrawable> recipeSlots, IFocusGroup focuses) {
    // don't care if only 1 part
    if (partSlots.size() > 1) {
      IRecipeSlotDrawable resultSlot = CategoryUtil.findSlot(recipeSlots, RESULT_SLOT);
      if (resultSlot != null) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
          width = height = CategoryUtil.getShapelessSize(getIngredients(recipe).size());
        }
        // find input materials and use to set the output
        List<MaterialVariantId> variants = new ArrayList<>(partSlots.size());
        for (int[] partSlot : partSlots) {
          ItemStack stack = recipeSlots.get(MantleJEIConstants.getCraftingIndex(partSlot[0], width, height)).getDisplayedItemStack().orElse(ItemStack.EMPTY);
          variants.add(MaterialRecipeCache.getMaterial(stack));
        }
        variants.addAll(recipe.getExtraMaterials());
        resultSlot.createDisplayOverrides().addItemStack(new MaterialIdNBT(variants).updateStack(plainResult.copy()));
      }
    }
  }
}
