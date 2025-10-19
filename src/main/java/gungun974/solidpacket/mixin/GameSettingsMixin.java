package gungun974.solidpacket.mixin;

import gungun974.solidpacket.IGameSettings;
import gungun974.solidpacket.SolidPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.OptionBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Mixin(value = GameSettings.class, remap = false)
public class GameSettingsMixin implements IGameSettings {
    @Unique
    public OptionBoolean scanAndDumpLeftoverPacket;

    @Override
    public OptionBoolean bta_solid_packet$getScanAndDumpLeftoverPacket() {
        return scanAndDumpLeftoverPacket;
    }

    @Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameSettings;optionsFile:Ljava/io/File;"))
    void registerBool(Minecraft minecraft, File file, CallbackInfo ci) {
        this.scanAndDumpLeftoverPacket = new OptionBoolean((GameSettings) (Object) this, "scanAndDumpLeftoverPacket", false);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    void readOptions(Minecraft minecraft, File file, CallbackInfo ci) {
        SolidPacket.SCAN_AND_DUMP_LEFTOVER_PACKET = this.scanAndDumpLeftoverPacket.value;
    }
}

