package slimeknights.tconstruct.common.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.client.armor.ArmorLayerRenderer;

/** Draws our armor with the layers of its materials */
@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerRendererMixin {
  @Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I", at = @At("HEAD"), cancellable = true)
  private <S> void tconstruct$renderArmor(EquipmentClientInfo.LayerType layer, ResourceKey<EquipmentAsset> asset, Model<? super S> model, S state, ItemStack stack, PoseStack matrices, SubmitNodeCollector collector, int light, Identifier playerTexture, int outline, int order, CallbackInfoReturnable<Integer> cir) {
    int next = ArmorLayerRenderer.submit(layer, model, state, stack, matrices, collector, light, outline, order);
    if (next >= 0) {
      cir.setReturnValue(next);
    }
  }
}
