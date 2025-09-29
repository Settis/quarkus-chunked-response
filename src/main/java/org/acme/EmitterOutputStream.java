package org.acme;

import io.smallrye.mutiny.subscription.MultiEmitter;

import java.io.OutputStream;
import java.util.Arrays;

public class EmitterOutputStream extends OutputStream {
    private final MultiEmitter<? super byte[]> multiEmitter;

    public EmitterOutputStream(MultiEmitter<? super byte[]> multiEmitter) {
        this.multiEmitter = multiEmitter;
    }

    @Override
    public void write(byte[] b) {
        multiEmitter.emit(b);
    }

    @Override
    public void write(byte[] b, int off, int len) {
        multiEmitter.emit(Arrays.copyOfRange(b, off, off + len));
    }

    @Override
    public void write(int b) {
        multiEmitter.emit(new byte[]{(byte) b});
    }

    @Override
    public void close() {
        multiEmitter.complete();
    }
}
