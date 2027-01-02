package slimeknights.mantle.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.TradeSets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.world.logic.AncientToolItemListing;

/** Lets the wandering trader sell ancient tools as its rare trade */
@Mixin(WanderingTrader.class)
public class WanderingTraderMixin {
  @WrapOperation(method = "updateTrades", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/wanderingtrader/WanderingTrader;addOffersFromTradeSet(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/trading/MerchantOffers;Lnet/minecraft/resources/ResourceKey;)V"))
  private void mantle$ancientTool(WanderingTrader self, ServerLevel level, MerchantOffers offers, ResourceKey<TradeSet> set, Operation<Void> original) {
    if (set == TradeSets.WANDERING_TRADER_UNCOMMON) {
      int size = level.registryAccess().lookupOrThrow(Registries.TRADE_SET).getOptional(set).map(trades -> trades.trades().size()).orElse(0);
      if (AncientToolItemListing.shouldOffer(self.getRandom(), size)) {
        MerchantOffer offer = AncientToolItemListing.getOffer(self.getRandom());
        if (offer != null) {
          offers.add(offer);
          return;
        }
      }
    }
    original.call(self, level, offers, set);
  }
}
