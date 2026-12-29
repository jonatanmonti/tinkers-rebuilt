package slimeknights.tconstruct.world.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.mantle.platform.client.EarlyResources;
import slimeknights.tconstruct.TConstruct;
import slimeknights.tconstruct.world.TinkerWorld;
import slimeknights.tconstruct.world.block.FoliageType;

import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Handles the color of slime plants, which depends on the position in the world */
public class SlimeColorizer {
  private SlimeColorizer() {}

  /** Map of slime foliage type to color */
  private static final Map<FoliageType,int[]> COLOR_MAP = new EnumMap<>(FoliageType.class);
  /** After how many blocks the pattern loops */
  public static final float LOOP = 256;
  public static final BlockPos LOOP_OFFSET = new BlockPos((int)(LOOP / 2), 0, (int)(LOOP / 2));

  /** Gets the color of the foliage at the given position */
  public static int getColorForPos(BlockPos pos, FoliageType type) {
    int[] buffer = COLOR_MAP.get(type);
    if (buffer == null) {
      return 0xFF000000 | type.getColor();
    }
    float x = Math.abs((LOOP - (Math.abs(pos.getX()) % (2 * LOOP))) / LOOP);
    float z = Math.abs((LOOP - (Math.abs(pos.getZ()) % (2 * LOOP))) / LOOP);
    if (x < z) {
      float tmp = x;
      x = z;
      z = tmp;
    }
    return 0xFF000000 | buffer[(int) (x * 255f) << 8 | (int) (z * 255f)];
  }

  /** Loads the colors from the resource pack */
  private static void load(ResourceManager manager) {
    for (FoliageType type : FoliageType.values()) {
      COLOR_MAP.remove(type);
      try (InputStream stream = manager.open(TConstruct.getResource("textures/colormap/" + type.getSerializedName() + "_grass_color.png")); NativeImage image = NativeImage.read(stream)) {
        if (image.getWidth() == 256 && image.getHeight() == 256) {
          COLOR_MAP.put(type, image.getPixels());
        }
      } catch (IOException e) {
        TConstruct.LOG.error("Failed to load slime colors", e);
      }
    }
  }

  /** Color for a type of foliage */
  private record Tint(FoliageType type, BlockPos offset) implements BlockTintSource {
    @Override
    public int color(BlockState state) {
      return 0xFF000000 | type.getColor();
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      return getColorForPos(pos.offset(offset), type);
    }
  }

  /** Registers all colors */
  public static void register() {
    EarlyResources.register(SlimeColorizer::load);
    for (FoliageType type : FoliageType.values()) {
      BlockColorRegistry.register(List.of(new Tint(type, BlockPos.ZERO)),
        TinkerWorld.vanillaSlimeGrass.get(type), TinkerWorld.earthSlimeGrass.get(type), TinkerWorld.skySlimeGrass.get(type),
        TinkerWorld.enderSlimeGrass.get(type), TinkerWorld.ichorSlimeGrass.get(type),
        TinkerWorld.slimeFern.get(type), TinkerWorld.slimeTallGrass.get(type), TinkerWorld.pottedSlimeFern.get(type));
      BlockColorRegistry.register(List.of(new Tint(type, LOOP_OFFSET)), TinkerWorld.slimeLeaves.get(type));
    }
    BlockColorRegistry.register(List.of(new Tint(FoliageType.SKY, LOOP_OFFSET)), TinkerWorld.skySlimeVine.get());
    BlockColorRegistry.register(List.of(new Tint(FoliageType.ENDER, LOOP_OFFSET)), TinkerWorld.enderSlimeVine.get());
  }
}
