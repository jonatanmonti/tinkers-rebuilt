package slimeknights.tconstruct.shared;
import slimeknights.tconstruct.TConstruct;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.client.model.ConnectedModel;
import slimeknights.mantle.client.MantleHud;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.gui.Font;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.screen.book.BookScreen;
import slimeknights.mantle.client.screen.book.StructureRenderer;
import slimeknights.tconstruct.library.client.book.TinkerBook;
import slimeknights.tconstruct.shared.item.TinkerBookItem.BookType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.client.Minecraft;
import slimeknights.mantle.platform.legacy.RecipeLookup;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tables.client.inventory.BaseTabbedScreen;
import slimeknights.tconstruct.common.recipe.RecipeCacheInvalidator;
import slimeknights.tconstruct.library.utils.HarvestTiers;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.client.materials.MaterialTooltipCache;
import slimeknights.tconstruct.library.client.ClientHooks;
import slimeknights.tconstruct.library.client.particle.TinkerParticles;
import slimeknights.tconstruct.tools.TinkerModifiers;
import slimeknights.tconstruct.gadgets.client.FancyArmorStandRenderer;
import slimeknights.tconstruct.gadgets.client.FancyItemFrameRenderer;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.world.TinkerWorld;
import slimeknights.tconstruct.world.client.TerracubeRenderer;
import slimeknights.tconstruct.world.client.TinkerSlimeRenderer;
import slimeknights.tconstruct.world.client.SkullModelHelper;
import slimeknights.tconstruct.tools.client.ToolClientEvents;
import slimeknights.tconstruct.tools.client.FluidEffectProjectileRenderer;
import slimeknights.tconstruct.tools.client.CrystalshotRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownShurikenRenderer;
import slimeknights.tconstruct.tools.client.material.ThrownToolRenderer;
import slimeknights.tconstruct.tools.client.material.CombatFishingHookRenderer;
import slimeknights.tconstruct.library.TinkerItemDisplays;
import slimeknights.tconstruct.smeltery.client.render.HeatingStructureBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.ProxyTankBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.CastingBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.GaugeBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.ChannelBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.FaucetBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.TankInventoryBlockEntityRenderer;
import slimeknights.tconstruct.smeltery.client.render.TankBlockEntityRenderer;
import slimeknights.mantle.client.render.InventoryBlockEntityRenderer;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.client.render.FluidModel;
import slimeknights.mantle.client.render.FaucetFluid;
import slimeknights.mantle.client.render.ChannelFluids;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import slimeknights.tconstruct.smeltery.client.screen.AlloyerScreen;
import slimeknights.tconstruct.smeltery.client.screen.SingleItemScreenFactory;
import slimeknights.tconstruct.smeltery.client.screen.HeatingStructureScreen;
import slimeknights.tconstruct.smeltery.client.screen.MelterScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerChestScreen;
import slimeknights.tconstruct.tables.client.inventory.ModifierWorktableScreen;
import slimeknights.tconstruct.tables.client.inventory.PartBuilderScreen;
import slimeknights.tconstruct.tables.client.inventory.TinkerStationScreen;
import slimeknights.tconstruct.tables.client.inventory.CraftingStationScreen;
import slimeknights.tconstruct.tables.block.entity.chest.TinkersChestBlockEntity;
import slimeknights.tconstruct.tools.client.ToolContainerScreen;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.world.client.SlimeColorizer;
import slimeknights.tconstruct.library.client.modifiers.ModifierIconManager;
import slimeknights.mantle.platform.legacy.ResourceColorManager;
import slimeknights.mantle.fluid.tooltip.FluidTooltipHandler;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.color.block.BlockTintSource;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import java.util.List;
import net.minecraft.client.renderer.item.ItemModels;
import slimeknights.mantle.platform.client.EarlyResources;
import slimeknights.tconstruct.library.client.armor.ArmorLayerRenderer;
import slimeknights.tconstruct.library.client.armor.ArmorModelManager;
import slimeknights.tconstruct.library.client.armor.texture.ArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.FixedArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.DyedArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.FirstArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.MaterialArmorTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.MaterialHasFallbackTextureSupplier;
import slimeknights.tconstruct.library.client.armor.texture.TrimArmorTextureSupplier;
import slimeknights.tconstruct.library.client.data.spritetransformer.FramesSpriteTransformer;
import slimeknights.tconstruct.library.client.data.spritetransformer.GreyToColorMapping;
import slimeknights.tconstruct.library.client.data.spritetransformer.GreyToSpriteTransformer;
import slimeknights.tconstruct.library.client.data.spritetransformer.IColorMapping;
import slimeknights.tconstruct.library.client.data.spritetransformer.ISpriteTransformer;
import slimeknights.tconstruct.library.client.data.spritetransformer.OffsettingSpriteTransformer;
import slimeknights.tconstruct.library.client.data.spritetransformer.RecolorSpriteTransformer;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.client.model.TinkerItemProperties;
import slimeknights.tconstruct.library.client.model.block.TankItemModel;
import slimeknights.tconstruct.library.client.model.tools.MaterialItemModel;
import slimeknights.tconstruct.library.client.model.tools.ToolItemModel;
import slimeknights.tconstruct.library.client.modifiers.DyedModifierModel;
import slimeknights.tconstruct.library.client.modifiers.ModifierModelMapManager;
import slimeknights.tconstruct.library.client.modifiers.NormalModifierModel;
import slimeknights.tconstruct.library.client.modifiers.PotionModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.BannerModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.CompoundModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.ConditionalModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.FluidModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.MaterialHasFallbackModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.MaterialModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.ModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.NestedModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.TankModifierModel;
import slimeknights.tconstruct.library.client.modifiers.model.TrimModifierModel;
import slimeknights.tconstruct.tools.client.SlimeskullModifierModel;

import static slimeknights.tconstruct.TConstruct.getResource;

/** Client side setup of the mod */
public class TinkerClient {
  private TinkerClient() {}

  public static void init() {
    // used by the command that generates textures
    ISpriteTransformer.SERIALIZER.registerDeserializer(RecolorSpriteTransformer.NAME, RecolorSpriteTransformer.DESERIALIZER);
    GreyToSpriteTransformer.init();
    ISpriteTransformer.SERIALIZER.registerDeserializer(OffsettingSpriteTransformer.NAME, OffsettingSpriteTransformer.DESERIALIZER);
    ISpriteTransformer.SERIALIZER.registerDeserializer(FramesSpriteTransformer.NAME, FramesSpriteTransformer.DESERIALIZER);
    IColorMapping.SERIALIZER.registerDeserializer(GreyToColorMapping.NAME, GreyToColorMapping.DESERIALIZER);

    ItemModels.ID_MAPPER.put(getResource("tool"), ToolItemModel.Unbaked.MAP_CODEC);
    ItemModels.ID_MAPPER.put(getResource("material"), MaterialItemModel.Unbaked.MAP_CODEC);
    ItemModels.ID_MAPPER.put(getResource("tank"), TankItemModel.Unbaked.MAP_CODEC);
    ItemModels.ID_MAPPER.put(getResource("retextured"), slimeknights.tconstruct.library.client.model.block.RetexturedItemModel.Unbaked.MAP_CODEC);
    net.minecraft.client.color.item.ItemTintSources.ID_MAPPER.put(getResource("modifier"), slimeknights.tconstruct.library.client.model.ModifierTintSource.MAP_CODEC);
    TinkerItemProperties.register();

    ModifierModel.LOADER.register(getResource("empty"), ModifierModel.EMPTY.getLoader());
    ModifierModel.LOADER.register(getResource("compound"), CompoundModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("conditional"), ConditionalModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("trait"), NestedModifierModel.Trait.LOADER);
    ModifierModel.LOADER.register(getResource("crafted"), NestedModifierModel.Crafted.LOADER);
    ModifierModel.LOADER.register(getResource("basic"), NormalModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("dyed"), DyedModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("material_index"), MaterialModifierModel.Index.LOADER);
    ModifierModel.LOADER.register(getResource("persistent_material"), MaterialModifierModel.PersistentData.LOADER);
    ModifierModel.LOADER.register(getResource("dyed_material"), MaterialModifierModel.Dyed.LOADER);
    ModifierModel.LOADER.register(getResource("potion"), PotionModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("armor_trim"), TrimModifierModel.Armor.LOADER);
    ModifierModel.LOADER.register(getResource("custom_trim"), TrimModifierModel.Custom.LOADER);
    ModifierModel.LOADER.register(getResource("banner"), BannerModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("fluid"), FluidModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("tank"), TankModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("material_has_fallback"), MaterialHasFallbackModifierModel.LOADER);
    ModifierModel.LOADER.register(getResource("slimeskull"), SlimeskullModifierModel.LOADER);

    ArmorTextureSupplier.LOADER.register(getResource("fixed"), FixedArmorTextureSupplier.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("dyed"), DyedArmorTextureSupplier.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("first_present"), FirstArmorTextureSupplier.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("material"), MaterialArmorTextureSupplier.Material.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("persistent_data"), MaterialArmorTextureSupplier.PersistentData.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("trim"), TrimArmorTextureSupplier.LOADER);
    ArmorTextureSupplier.LOADER.register(getResource("material_has_fallback"), MaterialHasFallbackTextureSupplier.LOADER);

    EarlyResources.register(MaterialRenderInfoLoader.INSTANCE::onReloadSafe);
    EarlyResources.register(ArmorModelManager::load);
    EarlyResources.register(ModifierModelMapManager.INSTANCE::onResourceManagerReload);
    EarlyResources.register(ModifierIconManager.INSTANCE::onReloadSafe);
    EarlyResources.register(ResourceColorManager.INSTANCE::onResourceManagerReload);
    FluidTooltipHandler.init();

    RenderItem.CUSTOM_DISPLAYS.put(getResource("melter"), TinkerItemDisplays.MELTER);
    RenderItem.CUSTOM_DISPLAYS.put(getResource("table"), TinkerItemDisplays.TABLE);
    RenderItem.CUSTOM_DISPLAYS.put(getResource("casting_table"), TinkerItemDisplays.CASTING_TABLE);
    RenderItem.CUSTOM_DISPLAYS.put(getResource("casting_basin"), TinkerItemDisplays.CASTING_BASIN);
    RenderItem.CUSTOM_DISPLAYS.put(getResource("fluid_cannon"), TinkerItemDisplays.FLUID_CANNON);
    EarlyResources.register(manager -> {
      ChannelFluids.REGISTRY.load(manager);
      FaucetFluid.REGISTRY.load(manager);
      FluidModel.REGISTRY.load(manager);
      RenderItem.STATE_REGISTRY.load(manager);
    });

    EarlyResources.register(manager -> {
      CombatFishingHookRenderer.clearCache();
      ArmorLayerRenderer.clearCache();
      MaterialTooltipCache.clearCache(manager);
      HarvestTiers.RELOAD_LISTENER.onReloadSafe(manager);
      ModifierManager.INSTANCE.getAllValues().forEach(modifier -> modifier.clearCache(PackType.CLIENT_RESOURCES));
    });

    // all variants of our glass have connected textures
    ConnectedModel.register(state -> {
      Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      return id.getNamespace().equals(TConstruct.MOD_ID) && id.getPath().contains("glass");
    });
    // blocks made from another block or a material, and those that show their fluid
    java.util.Set<String> anvils = java.util.Set.of("tinkers_anvil", "scorched_anvil", "fake_storage_block");
    java.util.Set<String> retextured = java.util.Set.of(
      "crafting_station", "tinker_station", "part_builder", "modifier_worktable", "smeltery_controller", "foundry_controller",
      "seared_drain", "seared_duct", "seared_chute", "scorched_drain", "scorched_duct", "scorched_chute");
    slimeknights.tconstruct.library.client.model.block.RetexturedBlockModel.register(state -> {
      Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      return id.getNamespace().equals(TConstruct.MOD_ID) && (retextured.contains(id.getPath()) || anvils.contains(id.getPath()));
    }, state -> anvils.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()));
    registerBooks();
    registerColors();
    registerScreens();
    registerBlockEntityRenderers();
    registerEntityRenderers();
    registerHooks();
    SkullModelHelper.init();
    TinkerParticles.init();
    MantleHud.init();
    ToolClientEvents.init();
  }

  private static void registerBooks() {
    BookLoader loader = new BookLoader();
    TinkerBook.initBook();
    Font font = BookScreen.getUniformFont();
    for (BookType type : BookType.values()) {
      TinkerBook.getBook(type).fontRenderer = font;
    }
    EarlyResources.register(loader::onResourceManagerReload);
    PictureInPictureRendererRegistry.register(context -> new StructureRenderer());
  }

  /** Fills the actions common code needs from the client */
  private static void registerHooks() {
    List<RecipeHolder<?>> received = new ArrayList<>();
    ClientHooks.receiveRecipes = (first, last, recipes) -> {
      if (first) {
        received.clear();
      }
      received.addAll(recipes);
      if (last) {
        RecipeLookup.setClientRecipes(RecipeLookup.of(received));
        received.clear();
        RecipeCacheInvalidator.reload(true);
      }
    };
    ClientHooks.updateStationScreen = () -> {
      if (Minecraft.getInstance().gui.screen() instanceof BaseTabbedScreen<?,?> screen) {
        screen.updateDisplay();
      }
    };
    ClientHooks.stationError = message -> {
      if (Minecraft.getInstance().gui.screen() instanceof BaseTabbedScreen<?,?> screen) {
        screen.error(message);
      }
    };
    ClientHooks.stationWarning = message -> {
      if (Minecraft.getInstance().gui.screen() instanceof BaseTabbedScreen<?,?> screen) {
        screen.warning(message);
      }
    };
    ClientHooks.updateStationRecipe = (pos, recipe) -> {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof TinkerStationBlockEntity station) {
        station.updateRecipe(recipe);
        if (minecraft.gui.screen() instanceof TinkerStationScreen screen && screen.getTileEntity() == station) {
          screen.updateDisplay();
        }
      }
    };
  }

  private static void registerEntityRenderers() {
    FancyItemFrameRenderer.registerModels();
    EntityRendererRegistry.register(TinkerGadgets.itemFrameEntity.get(), FancyItemFrameRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.armorStandEntity.get(), FancyArmorStandRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.glowBallEntity.get(), ThrownItemRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.eflnEntity.get(), ThrownItemRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.quartzShurikenEntity.get(), ThrownShurikenRenderer::new);
    EntityRendererRegistry.register(TinkerGadgets.flintShurikenEntity.get(), ThrownShurikenRenderer::new);
    EntityRendererRegistry.register(TinkerTools.indestructibleItem.get(), ItemEntityRenderer::new);
    EntityRendererRegistry.register(TinkerTools.crystalshotEntity.get(), CrystalshotRenderer::new);
    EntityRendererRegistry.register(TinkerTools.fishingHook.get(), CombatFishingHookRenderer::new);
    EntityRendererRegistry.register(TinkerTools.materialArrow.get(), ThrownToolRenderer::new);
    EntityRendererRegistry.register(TinkerTools.thrownShuriken.get(), ThrownShurikenRenderer::new);
    EntityRendererRegistry.register(TinkerTools.thrownTool.get(), ThrownToolRenderer::new);
    EntityRendererRegistry.register(TinkerModifiers.fluidSpitEntity.get(), FluidEffectProjectileRenderer::new);
    EntityRendererRegistry.register(TinkerModifiers.fireball.get(), context -> new ThrownItemRenderer<>(context, 0.75f, true));
    EntityRendererRegistry.register(TinkerWorld.skySlimeEntity.get(), context -> new TinkerSlimeRenderer(context, "sky_slime", "steel_slime"));
    EntityRendererRegistry.register(TinkerWorld.enderSlimeEntity.get(), context -> new TinkerSlimeRenderer(context, "ender_slime", "knightmetal_slime"));
    EntityRendererRegistry.register(TinkerWorld.terracubeEntity.get(), TerracubeRenderer::new);
  }

  private static void registerBlockEntityRenderers() {
    BlockEntityRendererRegistry.register(TinkerTables.craftingStationTile.get(), InventoryBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerTables.tinkerStationTile.get(), InventoryBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerTables.modifierWorktableTile.get(), InventoryBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerTables.partBuilderTile.get(), InventoryBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.tank.get(), TankBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.lantern.get(), TankBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.fluidCannon.get(), context -> new TankInventoryBlockEntityRenderer<>(BlockStateProperties.FACING));
    BlockEntityRendererRegistry.register(TinkerSmeltery.faucet.get(), FaucetBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.channel.get(), ChannelBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.gauge.get(), GaugeBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.table.get(), CastingBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.basin.get(), CastingBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.proxyTank.get(), ProxyTankBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.melter.get(), context -> new TankInventoryBlockEntityRenderer<>(BlockStateProperties.HORIZONTAL_FACING));
    BlockEntityRendererRegistry.register(TinkerSmeltery.alloyer.get(), TankBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.smeltery.get(), HeatingStructureBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.foundry.get(), HeatingStructureBlockEntityRenderer::new);
    BlockEntityRendererRegistry.register(TinkerSmeltery.castingTank.get(), context -> new TankInventoryBlockEntityRenderer<>(BlockStateProperties.HORIZONTAL_FACING));
  }

  private static void registerColors() {
    SlimeColorizer.register();
    BlockColorRegistry.register(List.of(new BlockTintSource() {
      @Override
      public int color(BlockState state) {
        return 0xFF000000 | TinkersChestBlockEntity.DEFAULT_COLOR;
      }

      @Override
      public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TinkersChestBlockEntity chest ? 0xFF000000 | chest.getColor() : color(state);
      }
    }), TinkerTables.tinkersChest.get());
  }

  private static void registerScreens() {
    MenuScreens.register(TinkerTables.craftingStationContainer.get(), CraftingStationScreen::new);
    MenuScreens.register(TinkerTables.tinkerStationContainer.get(), TinkerStationScreen::new);
    MenuScreens.register(TinkerTables.partBuilderContainer.get(), PartBuilderScreen::new);
    MenuScreens.register(TinkerTables.modifierWorktableContainer.get(), ModifierWorktableScreen::new);
    MenuScreens.register(TinkerTables.tinkerChestContainer.get(), TinkerChestScreen::new);
    MenuScreens.register(TinkerSmeltery.melterContainer.get(), MelterScreen::new);
    MenuScreens.register(TinkerSmeltery.smelteryContainer.get(), HeatingStructureScreen::new);
    MenuScreens.register(TinkerSmeltery.singleItemContainer.get(), new SingleItemScreenFactory());
    MenuScreens.register(TinkerSmeltery.alloyerContainer.get(), AlloyerScreen::new);
    MenuScreens.register(TinkerTools.toolContainer.get(), ToolContainerScreen::new);
  }
}
