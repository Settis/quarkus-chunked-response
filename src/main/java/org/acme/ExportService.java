package org.acme;

import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@ApplicationScoped
public class ExportService {
    public void exportFiles(ZipOutputStream stream, boolean shouldFail) throws IOException {
        for (int i=1; i<4; i++) {
            stream.putNextEntry(new ZipEntry("file"+i+".txt"));
            stream.write(("The content for file" + i + ".").getBytes(StandardCharsets.UTF_8));
            stream.closeEntry();
            stream.flush(); // for streaming content
        }
        if (shouldFail) {
            throw new IOException("Planned failure");
        }
    }
}
