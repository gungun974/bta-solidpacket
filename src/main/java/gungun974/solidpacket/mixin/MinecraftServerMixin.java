package gungun974.solidpacket.mixin;

import gungun974.solidpacket.SolidPacket;
import net.minecraft.core.net.PropertyManager;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MinecraftServer.class, remap = false)
public class MinecraftServerMixin {

    @Shadow public PropertyManager propertyManager;

    @Inject(method = "startServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/net/PropertyManager;getBooleanProperty(Ljava/lang/String;Z)Z", ordinal = 0))
    void readSetting(CallbackInfoReturnable<Boolean> cir) {
        SolidPacket.SCAN_AND_DUMP_LEFTOVER_PACKET = propertyManager.getBooleanProperty("scan-and-dump-leftover-packet", false);
    }
}
