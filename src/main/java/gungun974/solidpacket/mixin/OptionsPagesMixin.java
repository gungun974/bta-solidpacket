package gungun974.solidpacket.mixin;

import gungun974.solidpacket.IGameSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.option.OptionBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static gungun974.solidpacket.SolidPacket.SCAN_AND_DUMP_LEFTOVER_PACKET;
import static gungun974.solidpacket.SolidPacket.LOGGER;

@Mixin(value = OptionsPages.class, remap = false)
public class OptionsPagesMixin {
    @Shadow
    public static OptionsPage DEBUG;

    @Inject(method = "init", at = @At("TAIL"))
    private static void addOptions(CallbackInfo ci) {
        OptionBoolean scanAndDumpLeftoverPacket = ((IGameSettings) Minecraft.getMinecraft().gameSettings).bta_solid_packet$getScanAndDumpLeftoverPacket();

        DEBUG.withComponent(new ToggleableOptionComponent(scanAndDumpLeftoverPacket) {
            @Override
            protected void onChanged() {
                if (scanAndDumpLeftoverPacket.value != SCAN_AND_DUMP_LEFTOVER_PACKET) {
                    SCAN_AND_DUMP_LEFTOVER_PACKET = scanAndDumpLeftoverPacket.value;
                    if (SCAN_AND_DUMP_LEFTOVER_PACKET) {
                        LOGGER.info("SolidPacket will scan incoming packet and dump leftover.");
                    } else {
                        LOGGER.info("SolidPacket will not scan incoming packet and dump leftover.");
                    }
                }
                super.onChanged();
            }
        });
    }
}

