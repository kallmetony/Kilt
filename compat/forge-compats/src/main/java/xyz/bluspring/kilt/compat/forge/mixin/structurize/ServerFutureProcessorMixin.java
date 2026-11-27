package xyz.bluspring.kilt.compat.forge.mixin.structurize;

import com.moulberry.mixinconstraints.annotations.IfModLoaded;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// ServerFutureProcessor's queues are plain LinkedLists that only server code fills
// (client-side loads go through ClientFutureProcessor), but onWorldTick also runs for the
// client level on the render thread. Its isEmpty() -> peek() check then races with the server
// thread's poll() and peek() returns null -> NPE crash. Skip client levels entirely.
@IfModLoaded("structurize")
@Pseudo
@Mixin(targets = "com.ldtteam.structurize.storage.ServerFutureProcessor")
public class ServerFutureProcessorMixin {
    @Inject(method = "onWorldTick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void kilt$skipClientLevels(TickEvent.LevelTickEvent event, CallbackInfo ci) {
        if (event.level.isClientSide)
            ci.cancel();
    }
}
