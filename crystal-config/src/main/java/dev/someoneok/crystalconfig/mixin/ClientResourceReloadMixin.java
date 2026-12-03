package dev.someoneok.crystalconfig.mixin;

import dev.someoneok.crystalconfig.render.text.MsdfTextRenderer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ReloadableResourceManager.class)
abstract class ClientResourceReloadMixin {
    @Shadow @Final private PackType type;

    @Inject(method = "createReload", at = @At("RETURN"))
    private void crystalconfig$onReload(CallbackInfoReturnable<ReloadInstance> cir) {
        if (type == PackType.CLIENT_RESOURCES) {
            cir.getReturnValue().done().thenRun(MsdfTextRenderer::invalidateResources);
        }
    }
}
