package slimeknights.tconstruct.library.client.particle;

import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.AttackSweepParticle;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

import slimeknights.mantle.client.render.FluidRenderer;
import slimeknights.mantle.client.FluidDisplay;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.shared.block.SlimeType;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.world.TinkerWorld;

import java.util.function.Supplier;

/** Particles of the mod */
public class TinkerParticles {
  private TinkerParticles() {}

  public static void init() {
    ParticleProviderRegistry registry = ParticleProviderRegistry.getInstance();
    registry.register(TinkerTools.hammerAttackParticle.get(), AttackSweepParticle.Provider::new);
    registry.register(TinkerTools.axeAttackParticle.get(), AttackSweepParticle.Provider::new);
    registry.register(TinkerTools.bonkAttackParticle.get(), AttackSweepParticle.Provider::new);
    registry.register(TinkerWorld.skySlimeParticle.get(), new ItemProvider(() -> TinkerCommons.slimeball.get(SlimeType.SKY)));
    registry.register(TinkerWorld.enderSlimeParticle.get(), new ItemProvider(() -> TinkerCommons.slimeball.get(SlimeType.ENDER)));
    registry.register(TinkerWorld.terracubeParticle.get(), new ItemProvider(() -> Items.CLAY_BALL));
    registry.register(TinkerCommons.fluidParticle.get(), (data, level, x, y, z, xSpeed, ySpeed, zSpeed, random) -> {
      FluidStack fluid = data.getFluid();
      return fluid.isEmpty() ? null : new FluidParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, fluid);
    });
  }

  /** Pieces of an item */
  private static class ItemProvider extends BreakingItemParticle.ItemParticleProvider<SimpleParticleType> {
    private final Supplier<? extends Item> item;

    private ItemProvider(Supplier<? extends Item> item) {
      this.item = item;
    }

    @Override
    public net.minecraft.client.particle.Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux, net.minecraft.util.RandomSource random) {
      return new BreakingItemParticle(level, x, y, z, getSprite(new ItemStackTemplate(item.get()), level, random));
    }
  }

  /** Drops of a fluid */
  private static class FluidParticle extends SingleQuadParticle {
    private final int blockLight;
    private final float uo;
    private final float vo;

    private FluidParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, FluidStack fluid) {
      this(level, x, y, z, xSpeed, ySpeed, zSpeed, fluid, FluidDisplay.getStillSprite(fluid));
    }

    private FluidParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, FluidStack fluid, TextureAtlasSprite sprite) {
      super(level, x, y, z, xSpeed, ySpeed, zSpeed, sprite);
      int color = FluidDisplay.getColor(fluid);
      this.alpha = ((color >> 24) & 0xFF) / 255f;
      this.rCol = ((color >> 16) & 0xFF) / 255f;
      this.gCol = ((color >> 8) & 0xFF) / 255f;
      this.bCol = (color & 0xFF) / 255f;
      this.gravity = 1;
      this.quadSize /= 2;
      this.uo = this.random.nextFloat() * 3;
      this.vo = this.random.nextFloat() * 3;
      this.blockLight = fluid.getFluid().getFluidType().getLightLevel(fluid);
    }

    @Override
    protected Layer getLayer() {
      return Layer.TRANSLUCENT_TERRAIN;
    }

    @Override
    protected float getU0() {
      return sprite.getU((uo + 1) / 4);
    }

    @Override
    protected float getU1() {
      return sprite.getU(uo / 4);
    }

    @Override
    protected float getV0() {
      return sprite.getV(vo / 4);
    }

    @Override
    protected float getV1() {
      return sprite.getV((vo + 1) / 4);
    }

    @Override
    protected int getLightCoords(float partialTicks) {
      return FluidRenderer.withBlockLight(super.getLightCoords(partialTicks), blockLight);
    }
  }
}
