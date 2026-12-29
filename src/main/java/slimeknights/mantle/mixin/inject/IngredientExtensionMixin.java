package slimeknights.mantle.mixin.inject;

import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import slimeknights.mantle.platform.inject.IngredientExtension;

@Mixin(Ingredient.class)
public abstract class IngredientExtensionMixin implements IngredientExtension {}
