package gungun974.solidpacket.mixin;

import gungun974.solidpacket.SolidPacket;
import net.minecraft.core.net.packet.Packet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import gungun974.solidpacket.BoundedInputStream;

import java.io.*;
import java.util.Set;

@Mixin(value = Packet.class, remap = false)
public abstract class PacketMixin {
    @Shadow @Final private static Set serverBoundPacketIds;
    @Shadow @Final private static Set clientBoundPacketIds;

    @Inject(method = "readPacket", at = @At("HEAD"), cancellable = true)
    private static void readPacket(DataInputStream dis, boolean isServer, CallbackInfoReturnable<Packet> cir) throws IOException {
        cir.cancel();

        try {
            int id = dis.read();
            if (id == -1) {
                cir.setReturnValue(null);
                return;
            }

            int length = dis.readInt();
            if (length < 0) throw new IOException("Negative packet length " + length);

            boolean ok = (!isServer || serverBoundPacketIds.contains(id)) &&
                    ( isServer || clientBoundPacketIds.contains(id));

            if (!ok) {
                long n = length;
                while (n > 0) {
                    long ns = dis.skip(n);
                    if (ns > 0 && ns <= n) {
                        n -= ns;
                    } else if (ns == 0) {
                        if (dis.read() == -1) {
                            throw new EOFException();
                        }
                        n--;
                    } else {
                        throw new IOException("Unable to skip exactly");
                    }
                }
                throw new IOException("Bad packet id " + id);
            }

            BoundedInputStream bin = new BoundedInputStream(dis, length);
            DataInputStream innerDis = new DataInputStream(bin);

            Packet packet = Packet.getNewPacket(id);
            if (packet == null) throw new IOException("Bad packet id " + id);

            packet.read(innerDis);

            int leftover = bin.getRemaining();
            if (leftover > 0) {
                long skipped = bin.skip(leftover);
                SolidPacket.LOGGER.warn("Packet id {} didn't read everything ({} bytes left)", id, (leftover - skipped));
            }

            cir.setReturnValue(packet);

        } catch (EOFException eof) {
            SolidPacket.LOGGER.warn("PACKET: Reached end of stream");
            cir.setReturnValue(null);
        }
    }

    @Unique
    private static final ThreadLocal<ByteArrayOutputStream> writeBuffer =
            ThreadLocal.withInitial(ByteArrayOutputStream::new);

    @Inject(method = "writePacket", at = @At("HEAD"), cancellable = true)
    private static void writePacket(Packet packet, DataOutputStream dos, CallbackInfo ci) throws IOException {
        ci.cancel();
        dos.write(packet.getId());

        writeBuffer.get().reset();

        DataOutputStream innerDos = new DataOutputStream(writeBuffer.get());

        packet.write(innerDos);

        dos.writeInt(writeBuffer.get().size());

        writeBuffer.get().writeTo(dos);
    }
}
