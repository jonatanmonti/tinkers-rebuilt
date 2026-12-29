package slimeknights.tconstruct.library.json.predicate.tool;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.data.codec.LoadableCodec;
import slimeknights.mantle.data.predicate.IJsonPredicate;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** Component predicate for item predicates to match Tinker tools using {@link ToolStackPredicate} */
public record ToolStackItemPredicate(IJsonPredicate<IToolStackView> predicate) implements DataComponentPredicate {
  public static final Identifier ID = TConstruct.getResource("tool_stack");
  public static final Codec<ToolStackItemPredicate> CODEC = new LoadableCodec<>(ToolStackPredicate.LOADER).xmap(ToolStackItemPredicate::new, ToolStackItemPredicate::predicate);
  public static final Type<ToolStackItemPredicate> TYPE = new ConcreteType<>(CODEC);

  public static ToolStackItemPredicate ofContext(IJsonPredicate<IToolContext> predicate) {
    return new ToolStackItemPredicate(ToolStackPredicate.context(predicate));
  }

  @Override
  public boolean matches(DataComponentGetter components) {
    // tag check is important to prevent accidentally modifying the NBT of non-tools
    return components instanceof ItemStack stack && stack.is(TinkerTags.Items.MODIFIABLE) && predicate.matches(ToolStack.from(stack));
  }
}
