package slimeknights.mantle.platform.common;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

import java.util.stream.Stream;

/** Codec helpers missing from vanilla */
public class PlatformCodecs {
  private PlatformCodecs() {}

  /** Codec which parses the first or second, erroring if both work */
  public static <F,S> MapCodec<Either<F,S>> xor(MapCodec<F> first, MapCodec<S> second) {
    return new MapCodec<>() {
      @Override
      public <T> Stream<T> keys(DynamicOps<T> ops) {
        return Stream.concat(first.keys(ops), second.keys(ops)).distinct();
      }

      @Override
      public <T> DataResult<Either<F,S>> decode(DynamicOps<T> ops, MapLike<T> input) {
        DataResult<Either<F,S>> left = first.decode(ops, input).map(Either::left);
        DataResult<Either<F,S>> right = second.decode(ops, input).map(Either::right);
        boolean hasLeft = left.result().isPresent();
        boolean hasRight = right.result().isPresent();
        // optional fields always parse, so prefer the second if its field is the one present
        if (hasLeft && hasRight) {
          boolean leftPresent = first.keys(ops).anyMatch(key -> input.get(key) != null);
          return leftPresent ? DataResult.error(() -> "Both alternatives read successfully, cannot pick the correct one") : right;
        }
        if (hasLeft) {
          return left;
        }
        if (hasRight) {
          return right;
        }
        return left.apply2((x, y) -> y, right);
      }

      @Override
      public <T> RecordBuilder<T> encode(Either<F,S> input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
        return input.map(value -> first.encode(value, ops, prefix), value -> second.encode(value, ops, prefix));
      }
    };
  }

  /** Codec trying the first then the second when both reading and writing */
  public static <T> Codec<T> withAlternative(Codec<T> codec, Codec<T> alternative) {
    return Codec.either(codec, alternative).xmap(Either::unwrap, value -> codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, value).isSuccess() ? Either.left(value) : Either.right(value));
  }
}
