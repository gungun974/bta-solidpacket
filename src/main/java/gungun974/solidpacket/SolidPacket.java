package gungun974.solidpacket;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.util.GameStartEntrypoint;

public class SolidPacket implements ModInitializer, GameStartEntrypoint {
    public static final String MOD_ID = "solidpacket";

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static boolean SCAN_AND_DUMP_LEFTOVER_PACKET = true;

    @Override
    public void onInitialize() {
        LOGGER.info("SolidPacket initialized.");
    }

    @Override
    public void beforeGameStart() {

    }

    @Override
    public void afterGameStart() {
        if (SCAN_AND_DUMP_LEFTOVER_PACKET) {
            LOGGER.info("SolidPacket will scan incoming packet and dump leftover.");
        } else {
            LOGGER.info("SolidPacket will not scan incoming packet and dump leftover.");
        }
    }
}
