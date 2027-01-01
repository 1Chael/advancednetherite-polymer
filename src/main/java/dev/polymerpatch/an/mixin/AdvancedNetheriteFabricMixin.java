package dev.polymerpatch.an.mixin;

import dev.polymerpatch.an.AdvancedNetheritePolymer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the patch right after Advanced Netherite has registered its content,
 * while the registries are still writable.
 */
@Mixin(targets = "com.autovw.advancednetherite.AdvancedNetheriteFabric")
public class AdvancedNetheriteFabricMixin {
    @Inject(method = "onInitialize", at = @At("TAIL"))
    private void advancednetherite_polymer$afterInitialize(CallbackInfo ci) {
        AdvancedNetheritePolymer.patchAll();
    }
}
