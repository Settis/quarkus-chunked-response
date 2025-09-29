package org.acme;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Multi;
import io.vertx.core.Future;
import io.vertx.core.buffer.Buffer;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.ZipOutputStream;

@Path("/download")
public class DownloadResource {
    @Inject
    ExportService exportService;

    @GET
    @Path("streamingOutput")
    @Produces("application/zip")
    @Blocking
    public Response streamingOutput(@QueryParam("fail") boolean shouldFail) {
        StreamingOutput output = outputStream -> {
            ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(outputStream));
            exportService.exportFiles(zipOutputStream, shouldFail);
            zipOutputStream.close();
        };
        return Response.ok(output).build();
    }

    @GET
    @Path("multiOnly")
    @Produces("application/zip")
    @Blocking
    public Multi<byte[]> multiOnly(@QueryParam("fail") boolean shouldFail) {
        return Multi.createFrom().emitter(emitter -> {
            try {
                ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(new EmitterOutputStream(emitter)));
                exportService.exportFiles(zipOutputStream, shouldFail);
                zipOutputStream.close();
            } catch (IOException e) {
                emitter.fail(e);
            }
        });
    }

    @GET
    @Path("multiWithVertx")
    @Produces("application/zip")
    @Blocking
    public Multi<byte[]> multiWithVertx(@QueryParam("fail") boolean shouldFail, @Context io.vertx.core.http.HttpServerResponse resp) {
        return Multi.createFrom().emitter(emitter -> {
            try {
                ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(new EmitterOutputStream(emitter)));
                exportService.exportFiles(zipOutputStream, shouldFail);
                zipOutputStream.close();
            } catch (IOException e) {
                resp.reset();
            }
        });
    }

    @GET
    @Path("vertx")
    @Produces("application/zip")
    @Blocking
    public void vertx(@QueryParam("fail") boolean shouldFail, @Context io.vertx.core.http.HttpServerResponse resp) {
        resp.setChunked(true);
        try {
            ZipOutputStream zipOutputStream = new ZipOutputStream(new BufferedOutputStream(new OutputStream() {
                @Override
                public void write(byte[] b, int off, int len) {
                    Future.await(resp.write(Buffer.buffer(b).slice(off, len)));
                }

                @Override
                public void close() {
                    Future.await(resp.end());
                }

                @Override
                public void write(int i) {
                    write(new byte[] {(byte) i}, 0, 1);
                }
            }));
            exportService.exportFiles(zipOutputStream, shouldFail);
            zipOutputStream.close();
        } catch (IOException e) {
            resp.reset();
        }
    }
}
