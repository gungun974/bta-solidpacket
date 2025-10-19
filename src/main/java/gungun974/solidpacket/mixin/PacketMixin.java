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

    @Unique
    private static final ThreadLocal<byte[]> readBuffer =
            ThreadLocal.withInitial(() -> new byte[32]);

    @Unique
    private static void ensureReadCapacity(int minCapacity) {
        int oldCapacity = readBuffer.get().length;
        if (minCapacity > oldCapacity) {
            int newCapacity = newLength(oldCapacity, minCapacity - oldCapacity, oldCapacity);
            readBuffer.set(new byte[newCapacity]);
        }
    }

    @Unique
    private static int newLength(int oldLength, int minGrowth, int prefGrowth) {
        int newLength = oldLength + Math.max(minGrowth, prefGrowth >> 1);
        if (newLength < 0) {
            throw new OutOfMemoryError("Array size too large");
        }
        return newLength;
    }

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

            if (SolidPacket.SCAN_AND_DUMP_LEFTOVER_PACKET)  {
                ensureReadCapacity(length);

                dis.readFully(readBuffer.get(), 0, length);

                ByteArrayInputStream bais = new ByteArrayInputStream(readBuffer.get());

                BoundedInputStream bin = new BoundedInputStream(bais, length);

                DataInputStream innerDis = new DataInputStream(bin);

                Packet packet = Packet.getNewPacket(id);
                if (packet == null) throw new IOException("Bad packet id " + id);

                packet.read(innerDis);

                int leftover = bin.getRemaining();
                if (leftover > 0) {
                    byte[] dumpData = readBuffer.get();

                    StringBuilder dump = new StringBuilder();
                    dump.append(String.format(
                            "Packet id %d didn't read everything (%d bytes left)\n--- DUMP (len %d) ---\n",
                            id, (leftover), length
                    ));

                    final String RED = "\u001B[31m";
                    final String RESET = "\u001B[0m";

                    int unreadStart = length - leftover;
                    if (unreadStart < 0) unreadStart = length - leftover;

                    for (int i = 0; i < length; i += 16) {
                        dump.append(String.format("%04X: ", i));

                        StringBuilder ascii = new StringBuilder();
                        for (int j = 0; j < 16 && (i + j) < length; j++) {
                            int index = i + j;
                            byte b = dumpData[index];

                            boolean isUnread = index >= unreadStart;

                            if (isUnread) dump.append(RED);
                            dump.append(String.format("%02X ", b));
                            if (isUnread) dump.append(RESET);

                            char c = (b >= 32 && b < 127) ? (char) b : '.';
                            if (isUnread) ascii.append(RED).append(c).append(RESET);
                            else ascii.append(c);
                        }

                        int hexLen = (16 - Math.min(16, length - i)) * 3;
                        for (int s = 0; s < hexLen; s++) dump.append(' ');

                        dump.append(" | ").append(ascii).append('\n');
                    }

                    dump.append("--- END OF DUMP ---\n");
                    SolidPacket.LOGGER.warn(dump.toString());
                }

                cir.setReturnValue(packet);

            } else {
                BoundedInputStream bin = new BoundedInputStream(dis, length);

                DataInputStream innerDis = new DataInputStream(bin);

                Packet packet = Packet.getNewPacket(id);
                if (packet == null) throw new IOException("Bad packet id " + id);

                packet.read(innerDis);

                int leftover = bin.getRemaining();
                if (leftover > 0) {
                    SolidPacket.LOGGER.warn("Packet id {} didn't read everything ({} bytes left)", id, (leftover));
                }

                cir.setReturnValue(packet);

            }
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
