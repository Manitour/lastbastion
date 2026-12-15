package lastbastion.core.grind.client;

import lastbastion.core.grind.GrindNet;
import net.neoforged.neoforge.network.PacketDistributor;

/** Sends the three C2S grind payloads ({@link GrindNet}). Each method returns true once the payload is sent. */
final class GrindClientNet {
    private GrindClientNet() {}

    static boolean start() {
        PacketDistributor.sendToServer(new GrindNet.GrindStartPayload());
        return true;
    }

    /** {@code elapsedMs}: ms since the needle started moving (after the ready pause). */
    static boolean strike(int elapsedMs) {
        PacketDistributor.sendToServer(new GrindNet.GrindStrikePayload(elapsedMs));
        return true;
    }

    static boolean dbl(boolean accept) {
        PacketDistributor.sendToServer(new GrindNet.GrindDoublePayload(accept));
        return true;
    }
}
