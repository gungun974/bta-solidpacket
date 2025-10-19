package gungun974.solidpacket;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class BoundedInputStream extends FilterInputStream {
    private int remaining;

    public BoundedInputStream(InputStream in, int length) {
        super(in);
        if (length < 0) throw new IllegalArgumentException("Negative length");
        this.remaining = length;
    }

    @Override public int read() throws IOException {
        if (remaining <= 0) return -1;
        int b = in.read();
        if (b >= 0) remaining--;
        return b;
    }

    @Override public int read(byte[] b, int off, int len) throws IOException {
        if (remaining <= 0) return -1;
        int toRead = Math.min(len, remaining);
        int n = in.read(b, off, toRead);
        if (n > 0) remaining -= n;
        return n;
    }

    @Override public long skip(long n) throws IOException {
        long toSkip = Math.min(n, remaining);
        long s = in.skip(toSkip);
        if (s > 0) remaining -= s;
        return s;
    }

    public int getRemaining() { return remaining; }
}
