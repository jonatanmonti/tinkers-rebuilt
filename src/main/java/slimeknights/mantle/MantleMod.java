package slimeknights.mantle;

import slimeknights.mantle.platform.fluids.FluidBucketWrapper;
import slimeknights.mantle.loot.MantleLoot;
import fuzs.forgeconfigapiport.fabric.api.v6.ConfigRegistry;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import fuzs.forgeconfigapiport.fabric.fml.config.ModConfig.Type;
import slimeknights.mantle.config.Config;
import slimeknights.mantle.data.predicate.block.BlockPredicate;
import slimeknights.mantle.data.predicate.block.BlockPropertiesPredicate;
import slimeknights.mantle.data.predicate.damage.DamageSourcePredicate;
import slimeknights.mantle.data.predicate.damage.DamageTypePredicate;
import slimeknights.mantle.data.predicate.damage.SourceAttackerPredicate;
import slimeknights.mantle.data.predicate.damage.SourceMessagePredicate;
import slimeknights.mantle.data.predicate.entity.BlockAtEntityPredicate;
import slimeknights.mantle.data.predicate.entity.EntityPredicate;
import slimeknights.mantle.data.predicate.entity.HasEnchantmentEntityPredicate;
import slimeknights.mantle.data.predicate.entity.HasMobEffectPredicate;
import slimeknights.mantle.data.predicate.entity.LivingEntityEntityPredicate;
import slimeknights.mantle.data.predicate.entity.LivingEntityPredicate;
import slimeknights.mantle.data.predicate.fluid.FluidPredicate;
import slimeknights.mantle.data.predicate.fluid.FluidTypePredicate;
import slimeknights.mantle.data.predicate.item.ItemPredicate;
import slimeknights.mantle.fluid.MantleFluids;
import slimeknights.mantle.fluid.transfer.EmptyFluidContainerTransfer;
import slimeknights.mantle.fluid.transfer.EmptyFluidCopyDataTransfer;
import slimeknights.mantle.fluid.transfer.EmptyPotionTransfer;
import slimeknights.mantle.fluid.transfer.FillFluidContainerTransfer;
import slimeknights.mantle.fluid.transfer.FillFluidCopyDataTransfer;
import slimeknights.mantle.fluid.transfer.FluidContainerTransferManager;
import slimeknights.mantle.fluid.transfer.IFluidContainerTransfer;
import slimeknights.mantle.network.MantleNetwork;
import slimeknights.mantle.platform.Platform;
import slimeknights.mantle.platform.conditions.Conditions;
import slimeknights.mantle.platform.conditions.ICondition;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.mantle.recipe.condition.TagCombinationCondition;
import slimeknights.mantle.recipe.condition.TagEmptyCondition;
import slimeknights.mantle.recipe.condition.TagFilledCondition;
import slimeknights.mantle.recipe.helper.TagPreference;
import slimeknights.mantle.registration.MantleAttributes;
import slimeknights.mantle.registration.MantleData;
import slimeknights.mantle.registration.RegistrationHelper;

/** Startup of Mantle, called by {@link slimeknights.mantle.platform.ModEntry} */
public class MantleMod {
  private MantleMod() {}

  /** Queues everything to register */
  public static void construct() {
    ConfigRegistry.INSTANCE.register(Mantle.modId, Type.CLIENT, Config.CLIENT_SPEC, Mantle.modId + "-client.toml");
    ConfigRegistry.INSTANCE.register(Mantle.modId, Type.LOCAL, Config.COMMON_SPEC, Mantle.modId + "-common.toml");
    ConfigRegistry.INSTANCE.register(Mantle.modId, Type.SYNCED, Config.SERVER_SPEC, Mantle.modId + "-server.toml");

    Conditions.init();
    ICondition.REGISTRY.put(Mantle.getResource("tag_empty"), TagEmptyCondition.CODEC);
    ICondition.REGISTRY.put(Mantle.getResource("tag_filled"), TagFilledCondition.CODEC);
    ICondition.REGISTRY.put(Mantle.getResource("tag_combination_filled"), TagCombinationCondition.CODEC);

    FluidContainerTransferManager.INSTANCE.init();
    MantleRecipes.init(Platform.EVENT_BUS);
    MantleData.init(Platform.EVENT_BUS);
    MantleAttributes.init(Platform.EVENT_BUS);
    MantleNetwork.registerPackets();
    Platform.EVENT_BUS.addListener(slimeknights.mantle.platform.event.player.PlayerInteractEvent.RightClickBlock.class, slimeknights.mantle.item.book.LecternBookItem::interactWithBlock);
    registerLoaders();
    MantleLoot.init();
    FluidBucketWrapper.init();
    slimeknights.mantle.platform.legacy.Capability.registerLookups();
    slimeknights.mantle.platform.capabilities.HandlerStorage.register();
  }

  /** Called once all objects are registered */
  public static void setup() {
    TagPreference.init();
    MantleFluids.commonSetup();
    MantleAttributes.addAttributes();
    for (var block : RegistrationHelper.buildSignBlocks()) {
      BlockEntityTypes.SIGN.addValidBlock(block);
    }
    for (var block : RegistrationHelper.buildHangingSignBlocks()) {
      BlockEntityTypes.HANGING_SIGN.addValidBlock(block);
    }
  }

  /** Registers all JSON types */
  private static void registerLoaders() {
  IFluidContainerTransfer.LOADER.register(Mantle.getResource("fill_item"), FillFluidContainerTransfer.LOADER);
  IFluidContainerTransfer.LOADER.register(Mantle.getResource("fill_copy_data"), FillFluidCopyDataTransfer.LOADER);
  IFluidContainerTransfer.LOADER.register(Mantle.getResource("empty_item"), EmptyFluidContainerTransfer.LOADER);
  IFluidContainerTransfer.LOADER.register(Mantle.getResource("empty_copy_data"), EmptyFluidCopyDataTransfer.LOADER);
  IFluidContainerTransfer.LOADER.register(Mantle.getResource("empty_potion"), EmptyPotionTransfer.LOADER);

  // predicates
  {
    // block predicates
    BlockPredicate.LOADER.register(Mantle.getResource("requires_tool"), BlockPredicate.REQUIRES_TOOL.getLoader());
    BlockPredicate.LOADER.register(Mantle.getResource("blocks_motion"), BlockPredicate.BLOCKS_MOTION.getLoader());
    BlockPredicate.LOADER.register(Mantle.getResource("can_be_replaced"), BlockPredicate.CAN_BE_REPLACED.getLoader());
    BlockPredicate.LOADER.register(Mantle.getResource("block_properties"), BlockPropertiesPredicate.LOADER);

    // item predicates
    ItemPredicate.LOADER.register(Mantle.getResource("has_container"), ItemPredicate.HAS_CONTAINER.getLoader());
    ItemPredicate.LOADER.register(Mantle.getResource("may_have_transfer"), ItemPredicate.MAY_HAVE_TRANSFER.getLoader());

    // fluid predicates
    FluidPredicate.LOADER.register(Mantle.getResource("fluid_type"), FluidTypePredicate.LOADER);
    FluidPredicate.LOADER.register(Mantle.getResource("is_source"), FluidPredicate.SOURCE.getLoader());
    FluidPredicate.LOADER.register(Mantle.getResource("has_bucket"), FluidPredicate.HAS_BUCKET.getLoader());
    FluidPredicate.LOADER.register(Mantle.getResource("lighter_than_air"), FluidPredicate.LIGHTER_THAN_AIR.getLoader());

    // entity predicates
    // simple
    EntityPredicate.LOADER.register(Mantle.getResource("fire_immune"), EntityPredicate.FIRE_IMMUNE.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("can_freeze"), EntityPredicate.CAN_FREEZE.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("on_fire"), EntityPredicate.ON_FIRE.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("is_freezing"), EntityPredicate.IS_FREEZING.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("is_in_powdered_snow"), EntityPredicate.IS_IN_POWDERED_SNOW.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("on_ground"), EntityPredicate.ON_GROUND.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("crouching"), EntityPredicate.CROUCHING.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("sprinting"), EntityPredicate.SPRINTING.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("eyes_in_water"), EntityPredicate.EYES_IN_WATER.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("feet_in_water"), EntityPredicate.FEET_IN_WATER.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("underwater"), EntityPredicate.UNDERWATER.getLoader());
    EntityPredicate.LOADER.register(Mantle.getResource("raining_at"), EntityPredicate.RAINING.getLoader());
    // living simple
    LivingEntityPredicate.LOADER.register(Mantle.getResource("water_sensitive"), LivingEntityPredicate.WATER_SENSITIVE.getLoader());
    LivingEntityPredicate.LOADER.register(Mantle.getResource("blocking"), LivingEntityPredicate.BLOCKING.getLoader());
    LivingEntityPredicate.LOADER.register(Mantle.getResource("elytra_flying"), LivingEntityPredicate.ELYTRA_FLYING.getLoader());
    // property
    EntityPredicate.LOADER.register(Mantle.getResource("living"), LivingEntityEntityPredicate.LOADER);
    EntityPredicate.LOADER.register(Mantle.getResource("block_at_entity"), BlockAtEntityPredicate.LOADER);
    LivingEntityPredicate.LOADER.register(Mantle.getResource("has_enchantment"), HasEnchantmentEntityPredicate.LOADER);
    LivingEntityPredicate.LOADER.register(Mantle.getResource("has_effect"), HasMobEffectPredicate.LOADER);

    // damage predicates
    // simple
    DamageSourcePredicate.LOADER.register(Mantle.getResource("has_entity"), DamageSourcePredicate.HAS_ENTITY.getLoader());
    DamageSourcePredicate.LOADER.register(Mantle.getResource("is_indirect"), DamageSourcePredicate.IS_INDIRECT.getLoader());
    DamageSourcePredicate.LOADER.register(Mantle.getResource("can_protect"), DamageSourcePredicate.CAN_PROTECT.getLoader());
    // fields
    DamageSourcePredicate.LOADER.register(Mantle.getResource("damage_type"), DamageTypePredicate.LOADER);
    DamageSourcePredicate.LOADER.register(Mantle.getResource("message"), SourceMessagePredicate.LOADER);
    DamageSourcePredicate.LOADER.register(Mantle.getResource("attacker"), SourceAttackerPredicate.LOADER);
  }
  }
}
