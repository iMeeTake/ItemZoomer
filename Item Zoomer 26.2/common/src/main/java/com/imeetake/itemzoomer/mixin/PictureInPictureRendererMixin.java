package com.imeetake.itemzoomer.mixin;

import com.imeetake.itemzoomer.render.ZoomedItemPIPRenderer;
import com.imeetake.itemzoomer.render.ZoomedItemRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PictureInPictureRenderer.class)
public class PictureInPictureRendererMixin {

    @WrapOperation(
            method = "prepare",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures(Lnet/minecraft/client/renderer/SubmitNodeStorage;)V"
            )
    )
    private void itemzoomer$guardRenderAllFeatures(FeatureRenderDispatcher dispatcher, SubmitNodeStorage storage, Operation<Void> original) {
        if ((Object) this instanceof ZoomedItemPIPRenderer) {
            try {
                original.call(dispatcher, storage);
            } catch (Throwable t) {
                ZoomedItemRenderer.logCurrentRenderFailure(t);
            }
        } else {
            original.call(dispatcher, storage);
        }
    }
}
