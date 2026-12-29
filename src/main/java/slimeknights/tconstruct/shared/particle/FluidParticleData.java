package slimeknights.tconstruct.shared.particle;

import net.minecraft.network.codec.StreamCodec;
import com.mojang.serialization.MapCodec;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.serialization.Codec;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import slimeknights.mantle.platform.fluids.FluidStack;
import slimeknights.mantle.platform.fluids.FluidType;

/** Particle data for a fluid particle */
@RequiredArgsConstructor
public class FluidParticleData implements ParticleOptions {
  @Getter
  private final ParticleType<FluidParticleData> type;
  @Getter
  private final FluidStack fluid;

  /** Particle type for a fluid particle */
  public static class Type extends ParticleType<FluidParticleData> {
    private final MapCodec<FluidParticleData> codec = FluidStack.CODEC.fieldOf("fluid").xmap(fluid -> new FluidParticleData(this, fluid), data -> data.fluid);
    private final StreamCodec<RegistryFriendlyByteBuf,FluidParticleData> streamCodec = StreamCodec.of((buffer, data) -> data.fluid.writeToPacket(buffer), buffer -> new FluidParticleData(this, FluidStack.readFromPacket(buffer)));
    public Type() {
      super(false);
    }

    @Override
    public MapCodec<FluidParticleData> codec() {
      return codec;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf,FluidParticleData> streamCodec() {
      return streamCodec;
    }
  }
}
