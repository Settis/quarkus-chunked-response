# Download ZIP archive via Quarkus

The project describes approaches to downloading a ZIP archive that is assembled on the fly.
Requirements are:
- assemble and transfer the archive in chunks
- make the client aware of assembling errors

## Idea description
If something goes wrong on the server, we can respond with a 5XX error. But what if we sent the response header already, as well as several chunks of the archive? At this point, the response cannot be reverted.

We can try to fail the archive delivery on the transport layer. The HTTP Chunked transfer encoding requires finishing the stream with the special "last-chunk". If the "last-chunk" wasn't sent, tools like `wget` and `curl` can detect it and exit with a non-zero code.

## Implementation
Here are several attempts by me to implement the idea above.

### DownloadResource::streamingOutput
On exception, Quarkus sends the "last-chunk". So from tools point of view, the archive downloaded well.

### DownloadResource::multiOnly
This approach also closes the stream correctly. But on top of that, I have the following exception:
```
ERROR [org.jbo.res.rea.ser.han.PublisherResponseHandler] (vert.x-eventloop-thread-0) Exception in SSE server handling, impossible to send it to client: java.io.IOException
```
It seems like I'm trying to do some weird, unplanned things.

### DownloadResource::multiWithVertx
Using a low-level HttpServerResponse, I can break the connection abruptly. This works exactly as I planned. Unfortunately, here I mixed Mutiny and Vertx core. This currently works, but I am unsure if it is reliable.

### DownloadResource::vertx
Here I'm trying to use Vertx core only. Unfortunately, the OutputStream is meant to be synchronous, but `HttpServerResponse::write` and `end` are asynchronous. When I try to `await` them, I've got an exception:
```
java.lang.IllegalStateException: Cannot be called on a Vert.x worker thread
```

## Summary
High-level Quarkus APIs always finish chunked responses cleanly, even on error, so clients cannot detect incomplete downloads. Low-level Vert.x allows aborting the stream, but mixing with Mutiny feels unreliable, and pure Vert.x usage leads to `IllegalStateException`. 

**Question:** Is there an official way in Quarkus to fail a chunked response so the client notices?
