package slimeknights.tconstruct.library.client.armor.texture;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import slimeknights.mantle.data.listener.ResourceValidator;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.data.registry.GenericLoaderRegistry;
import slimeknights.mantle.data.registry.GenericLoaderRegistry.IHaveLoader;

import javax.annotation.Nullable;

/** Logic to create textures for a single layer of worn armor */
public interface ArmorTextureSupplier extends IHaveLoader {
  /** Folder for textures of worn armor */
  String FOLDER = "textures/tinker_armor";
  /** Knows which textures exist */
  ResourceValidator TEXTURE_VALIDATOR = new ResourceValidator(FOLDER, FOLDER, ".png");

  /** Supplier which never draws */
  ArmorTextureSupplier EMPTY = new ArmorTextureSupplier() {
    @Override
    public ArmorTexture getArmorTexture(ItemStack stack, TextureType textureType) {
      return ArmorTexture.EMPTY;
    }

    @Override
    public RecordLoadable<? extends ArmorTextureSupplier> getLoader() {
      throw new UnsupportedOperationException("Cannot datagen an empty texture supplier.");
    }
  };
  /** Registry of all supplier types */
  GenericLoaderRegistry<ArmorTextureSupplier> LOADER = new GenericLoaderRegistry<>("Armor texture type", EMPTY, true);

  /** Gets the texture for the given stack, {@link ArmorTexture#EMPTY} if nothing is drawn */
  ArmorTexture getArmorTexture(ItemStack stack, TextureType textureType);

  /** Draws a single layer */
  interface ArmorTexture {
    ArmorTexture EMPTY = new ArmorTexture() {
      @Override
      public <S> void submit(Model<? super S> model, S state, PoseStack matrices, OrderedSubmitNodeCollector collector, int light, int outline, boolean hasGlint) {}
    };

    <S> void submit(Model<? super S> model, S state, PoseStack matrices, OrderedSubmitNodeCollector collector, int light, int outline, boolean hasGlint);
  }

  /** Part of the armor being drawn */
  enum TextureType {
    ARMOR, LEGGINGS, WINGS;

    /** Gets the type for a layer of the game, null if we have no textures for it */
    @Nullable
    public static TextureType fromLayer(LayerType layer) {
      return switch (layer) {
        case HUMANOID -> ARMOR;
        case HUMANOID_LEGGINGS -> LEGGINGS;
        case WINGS -> WINGS;
        default -> null;
      };
    }
  }

  /** Gets the full path to a texture */
  static Identifier getTexturePath(Identifier name) {
    return name.withPath(FOLDER + '/' + name.getPath() + ".png");
  }
}
