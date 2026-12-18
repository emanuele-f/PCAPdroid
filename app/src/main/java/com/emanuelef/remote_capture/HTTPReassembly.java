/*
 * This file is part of PCAPdroid.
 *
 * PCAPdroid is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * PCAPdroid is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with PCAPdroid.  If not, see <http://www.gnu.org/licenses/>.
 *
 * Copyright 2022-26 - Emanuele Faranda
 */

package com.emanuelef.remote_capture;

import com.emanuelef.remote_capture.model.PayloadChunk;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import java.util.zip.Inflater;
import org.brotli.dec.BrotliInputStream;

public class HTTPReassembly {
    private static final String TAG = "HTTPReassembly";
    private static final int MAX_HEADERS_SIZE = 1024;
    private boolean mReadingHeaders;
    private boolean mChunkedEncoding;
    private ContentEncoding mContentEncoding;
    private int mContentLength;
    private int mHeadersSize;
    private int mBodySize;
    private int mChunkCrlfToSkip;
    private final ArrayList<PayloadChunk> mHeaders = new ArrayList<>();
    private final ArrayList<PayloadChunk> mBody = new ArrayList<>();
    private final ReassemblyListener mListener;
    private final boolean mDumpPayload;
    private boolean mReassembleChunks;
    private boolean mSwitchingProtocols = false;
    private boolean mWebsocketUpgrade = false;
    private boolean mInvalidHttp;
    private PayloadChunk mFirstChunk;
    private WebSocketDecoder mWebSocketDecoder;

    /**
     * @param reassembleChunks if false, all the chunks will be considered as RAW chunks
     * @param listener a listener for the reassembly
     * @param dumpPayload if false, PayloadChunk notified via onChunkReassembled will have no payload
     */
    public HTTPReassembly(boolean reassembleChunks, ReassemblyListener listener, boolean dumpPayload) {
        mListener = listener;
        mReassembleChunks = reassembleChunks;
        mDumpPayload = dumpPayload;
        reset();
    }

    public HTTPReassembly(boolean reassembleChunks, ReassemblyListener listener) {
        this(reassembleChunks, listener, true);
    }

    private enum ContentEncoding {
        UNKNOWN,
        GZIP,
        DEFLATE,
        BROTLI,
        ZSTD,
    }

    private boolean isTx() {
        return (mFirstChunk != null) && mFirstChunk.is_sent;
    }

    private void reset() {
        mReadingHeaders = true;
        mContentEncoding = ContentEncoding.UNKNOWN;
        mChunkedEncoding = false;
        mContentLength = -1;
        mFirstChunk = null;
        mHeadersSize = 0;
        mChunkCrlfToSkip = 0;
        mHeaders.clear();
        mBody.clear();

        // Do not reset, these affects the whole connection
        //upgradeFound = false;
        //mInvalidHttp = false;
    }

    public interface ReassemblyListener {
        void onChunkReassembled(PayloadChunk chunk);
    }

    private void log_d(String msg) {
        Log.d(TAG + "(" + (isTx() ? "TX" : "RX") + ")", msg);
    }

    /* The request/response tab shows reassembled HTTP chunks.
     * Reassembling chunks is requires when using a content-encoding like gzip since we can only
     * decode the data when we have the full chunk and we cannot determine data bounds.
     *
     * When reading data via the MitmReceiver, mitmproxy already performs chunks reassembly and
     * also handles HTTP/2 so that we only get the payload.
     *
     * Similarly, also ushark performs HTTP/2 request/reply reassembly, so we always get the whole
     * HTTP headers and body in a single chunk. With ushark, though, HTTP/2 replies may arrive in
     * a different order (due to HTTP/2 multiplexing). chunk.stream_id is used by ConnectionDescriptor
     * to associate the reply to the correct request.
     */
    public void handleChunk(PayloadChunk chunk) {
        if (mSwitchingProtocols) {
            if (mWebsocketUpgrade) {
                chunk.type = PayloadChunk.ChunkType.WEBSOCKET;

                if (mDumpPayload) {
                    // when reading from ushark, pass all the Websocket data to the decoder
                    if (mWebSocketDecoder == null) {
                        // Initialize decoder - all future chunks will be routed through it
                        // Filter out control frames (ping/pong/close) as they're not relevant for payload display
                        mWebSocketDecoder = new WebSocketDecoder(decoded -> {
                            if (!WebSocketDecoder.isControlOpcode(decoded.wsOpcode))
                                mListener.onChunkReassembled(decoded);
                        });
                    }

                    mWebSocketDecoder.handleChunk(chunk);
                }
            }

            // protocols switched, not HTTP anymore
            return;
        }

        if (mReassembleChunks && mReadingHeaders && (mHeadersSize == 0)) {
            // Ignore the empty lines before the start line (RFC 9112, Section 2.2), e.g. the
            // final \r\n of a chunked message, when received separately from the last chunk
            int start = 0;
            while (((start + 1) < chunk.payload.length) && (chunk.payload[start] == '\r') && (chunk.payload[start + 1] == '\n'))
                start += 2;

            if (start > 0) {
                if (start == chunk.payload.length)
                    return;

                chunk = chunk.subchunk(start, chunk.payload.length - start);
            }
        }

        int body_start = 0;
        byte[] payload = chunk.payload;
        boolean chunked_complete = false;

        if (mFirstChunk == null)
            mFirstChunk = chunk.withPayload(null);

        if(mReadingHeaders) {
            // Reading the HTTP headers
            int headers_end = Utils.getEndOfHTTPHeaders(payload);
            int headers_size = (headers_end == 0) ? payload.length : headers_end;
            boolean is_first_line = (mHeadersSize == 0);
            mHeadersSize += headers_size;

            try(BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(payload, 0, headers_size)))) {
                String line = reader.readLine();

                if (is_first_line && (line != null)) {
                    if (chunk.is_sent) {
                        int first_space = line.indexOf(' ');
                        int second_space = line.indexOf(' ', first_space + 1);

                        if ((first_space > 0) && (second_space > 0)) {
                            mFirstChunk.httpMethod = line.substring(0, first_space).toUpperCase();
                            mFirstChunk.httpVersion = line.substring(second_space + 1);
                            String path = line.substring(first_space + 1, second_space);

                            if (!path.startsWith("/")) {
                                // it may include the protocol and host
                                int proto_sep = path.indexOf("://");

                                if (proto_sep > 0)
                                    path = path.substring(proto_sep + 3);

                                int slash = path.indexOf('/');
                                if (slash > 0) {
                                    mFirstChunk.httpHost = path.substring(0, slash);
                                    path = path.substring(slash);
                                }
                            }

                            int query_start = path.indexOf('?');
                            if (query_start >= 0) {
                                mFirstChunk.httpQuery = path.substring(query_start);
                                path = path.substring(0, query_start);
                            }

                            mFirstChunk.httpPath = path;

                            //log_d(mFirstChunk.httpMethod + " " + mFirstChunk.httpPath);
                        }
                    } else if (line.startsWith("HTTP/")) {
                        int first_space = line.indexOf(' ');
                        if (first_space > 0) {
                            mFirstChunk.httpVersion = line.substring(0, first_space);

                            try {
                                // NOTE: the response status may be missing when the response is reconstructed by the ushark HTTP2 reassembly
                                int second_space = line.indexOf(' ', first_space + 1);

                                mFirstChunk.httpResponseCode = Integer.parseInt(line.substring(first_space + 1,
                                        (second_space > 0) ? second_space : line.length()));

                                if (second_space > 0)
                                    mFirstChunk.httpResponseStatus = line.substring(second_space + 1);
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                }

                while((line != null) && (!line.isEmpty())) {
                    line = line.toLowerCase();
                    //log_d("[HEADER] " + line);

                    if(line.startsWith("content-encoding: ")) {
                        String contentEncoding = line.substring(18);

                        log_d("Content-Encoding: " + contentEncoding);

                        switch (contentEncoding) {
                            case "gzip":
                                mContentEncoding = ContentEncoding.GZIP;
                                break;
                            case "deflate":
                                // test with http://carsten.codimi.de/gzip.yaws/daniels.html?deflate=on
                                mContentEncoding = ContentEncoding.DEFLATE;
                                break;
                            case "br":
                                // test with google.com
                                mContentEncoding = ContentEncoding.BROTLI;
                                break;
                            case "zstd":
                                mContentEncoding = ContentEncoding.ZSTD;
                                break;
                        }
                    } else if(line.startsWith("content-type: ")) {
                        int endIdx = line.indexOf(";");
                        mFirstChunk.httpContentType = line.substring(14, (endIdx > 0) ? endIdx : line.length());

                        log_d("Content-Type: " + mFirstChunk.httpContentType);
                    } else if(line.startsWith("content-length: ")) {
                        try {
                            mContentLength = Integer.parseInt(line.substring(16));
                            log_d("Content-Length: " + mContentLength);
                        } catch (NumberFormatException ignored) {}
                    } else if(line.startsWith("upgrade: ")) {
                        log_d("Upgrade found, stop parsing");
                        mSwitchingProtocols = true;
                        mReassembleChunks = false;

                        if (line.startsWith("upgrade: websocket")) {
                            log_d("websocket upgrade");
                            mWebsocketUpgrade = true;
                        }
                    } else if(line.equals("transfer-encoding: chunked")) {
                        log_d("Detected chunked encoding");
                        mChunkedEncoding = true;
                    } else if(line.startsWith("host: ")) {
                        log_d("Detected HTTP host");
                        mFirstChunk.httpHost = line.substring(6);
                    }

                    line = reader.readLine();
                }
            } catch (IOException ignored) {}

            if(headers_end > 0) {
                mReadingHeaders = false;
                body_start = headers_end;

                if (mDumpPayload)
                    mHeaders.add(chunk.subchunk(0, body_start));
            } else {
                if(mHeadersSize > MAX_HEADERS_SIZE) {
                    log_d("Assuming not HTTP");

                    // Assume this is not valid HTTP traffic
                    mReadingHeaders = false;
                    mReassembleChunks = false;
                    mInvalidHttp = true;
                }

                // Headers span all the packet
                if (mDumpPayload)
                    mHeaders.add(chunk);
                body_start = payload.length;
            }
        }

        // When mReassembleChunks is false, each chunk should be passed to the mListener
        if(!mReassembleChunks)
            mReadingHeaders = false;

        boolean httpRst = false;
        if (mReadingHeaders && chunk.isHttp2Rst()) {
            mReadingHeaders = false;
            httpRst = true;
        }

        if(!mReadingHeaders) {
            // Reading HTTP body
            int body_size = payload.length - body_start;
            int new_body_start = -1;

            if((mChunkCrlfToSkip > 0) && (body_size > 0)) {
                int to_skip = Math.min(mChunkCrlfToSkip, body_size);
                body_start += to_skip;
                body_size -= to_skip;
                mChunkCrlfToSkip -= to_skip;
            }

            if(mChunkedEncoding && (mContentLength < 0) && (body_size > 0)) {
                try(BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(payload, body_start, body_size)))) {
                    String line = reader.readLine();
                    if(line != null) {
                        try {
                            // Each chunk starts with the chunk length
                            mContentLength = Integer.parseInt(line, 16);
                            body_start += line.length() + 2;
                            body_size -= line.length() + 2;

                            log_d("Chunk length: " + mContentLength);

                            if(mContentLength == 0) {
                                chunked_complete = true;

                                // The last chunk is followed by the optional trailers and by a final \r\n,
                                // which are not part of the body
                                if((body_size >= 2) && (payload[body_start] == '\r') && (payload[body_start + 1] == '\n'))
                                    new_body_start = body_start + 2;
                                else
                                    new_body_start = Utils.getEndOfHTTPHeaders(payload, body_start);

                                body_size = 0;
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                } catch (IOException ignored) {}
            }

            // NOTE: Content-Length is optional in HTTP/2.0, mitmproxy reconstructs the entire message
            if(body_size > 0) {
                if(mContentLength > 0) {
                    //log_d("body: " + body_size + " / " + mContentLength);
                    if(body_size < mContentLength)
                        mContentLength -= body_size;
                    else {
                        body_size = mContentLength;
                        new_body_start = body_start + mContentLength;
                        mContentLength = -1;

                        // With chunked encoding, skip the trailing \r\n, which may be in the next chunk
                        if(mChunkedEncoding) {
                            new_body_start += 2;

                            if(new_body_start > payload.length)
                                mChunkCrlfToSkip = new_body_start - payload.length;
                        }
                    }
                }

                if (mDumpPayload) {
                    if ((body_start == 0) && (body_size == chunk.payload.length))
                        mBody.add(chunk);
                    else
                        mBody.add(chunk.subchunk(body_start, body_size));
                }

                mBodySize += body_size;
            }

            if(chunked_complete || !mReassembleChunks)
                mChunkedEncoding = false;

            if(((mContentLength <= 0) || !mReassembleChunks)
                    && !mChunkedEncoding) {
                PayloadChunk to_add;

                if (mDumpPayload) {
                    // Reassemble the chunks (NOTE: gzip is applied only after all the chunks are collected)
                    PayloadChunk headers = reassembleChunks(mHeaders);
                    PayloadChunk body = !mBody.isEmpty() ? reassembleChunks(mBody) : null;

                    //log_d("mContentLength=" + mContentLength + ", mReassembleChunks=" + mReassembleChunks + ", mChunkedEncoding=" + mChunkedEncoding);

                    if ((body != null) && (mContentEncoding != ContentEncoding.UNKNOWN))
                        decodeBody(body);

                    if (body != null) {
                        // Reassemble headers and body into a single chunk
                        byte[] reassembly = new byte[headers.payload.length + body.payload.length];
                        System.arraycopy(headers.payload, 0, reassembly, 0, headers.payload.length);
                        System.arraycopy(body.payload, 0, reassembly, headers.payload.length, body.payload.length);

                        to_add = body.withPayload(reassembly);
                    } else
                        to_add = headers;
                } else
                    to_add = mFirstChunk;

                if (mInvalidHttp)
                    to_add.type = PayloadChunk.ChunkType.RAW;
                else {
                    to_add.httpContentType = mFirstChunk.httpContentType;
                    to_add.httpResponseCode = mFirstChunk.httpResponseCode;
                    to_add.httpResponseStatus = mFirstChunk.httpResponseStatus;
                    to_add.httpMethod = mFirstChunk.httpMethod;
                    to_add.httpHost = mFirstChunk.httpHost;
                    to_add.httpPath = mFirstChunk.httpPath;
                    to_add.httpQuery = mFirstChunk.httpQuery;
                    to_add.httpVersion = mFirstChunk.httpVersion;
                    to_add.httpBodyLength = mBodySize;

                    if (httpRst)
                        // this is necessary when mDumpPayload=false, to ensure that
                        // the chunk is marked as HTTP RST
                        to_add.setHttpRst();
                }

                mBodySize = 0;

                if ((to_add.type == PayloadChunk.ChunkType.HTTP)) {
                    Log.d(TAG, "Reassembled HTTP " +
                            (to_add.isHttp2Rst() ? "RST" : (to_add.is_sent ? "request" : "response")));
                }

                mListener.onChunkReassembled(to_add);
                reset(); // mReadingHeaders = true
            }

            if((new_body_start > 0) && (chunk.payload.length > new_body_start)) {
                // Part of this chunk should be processed as a new chunk
                handleChunk(chunk.subchunk(new_body_start, chunk.payload.length - new_body_start));
            }
        }
    }

    private void decodeBody(PayloadChunk body) {
        InputStream inputStream = null;

        //log_d("Decoding as " + mContentEncoding.name().toLowerCase());

        try(ByteArrayInputStream bis = new ByteArrayInputStream(body.payload)) {
            switch (mContentEncoding) {
                case GZIP:
                    inputStream = new GZIPInputStream(bis);
                    break;
                case DEFLATE:
                    inputStream = new InflaterInputStream(bis, new Inflater(true));
                    break;
                case BROTLI:
                    inputStream = new BrotliInputStream(bis);
                    break;
                case ZSTD:
                    body.payload = ZstdDecoder.decompress(body.payload);
                    break;
            }

            if(inputStream != null) {
                try(ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                    byte[] buf = new byte[1024];
                    int read;

                    while ((read = inputStream.read(buf)) != -1)
                        bos.write(buf, 0, read);

                    // success
                    body.payload = bos.toByteArray();
                }
            }
        } catch (IOException ignored) {
            log_d(mContentEncoding.name().toLowerCase() + " decoding failed");
            //ignored.printStackTrace();
        } finally {
            Utils.safeClose(inputStream);
        }
    }

    private PayloadChunk reassembleChunks(ArrayList<PayloadChunk> chunks) {
        if(chunks.size() == 1)
            return chunks.get(0);

        int size = 0;
        for(PayloadChunk chunk: chunks)
            size += chunk.payload.length;

        byte[] reassembly = new byte[size];
        int sofar = 0;

        for(PayloadChunk chunk: chunks) {
            System.arraycopy(chunk.payload, 0, reassembly, sofar, chunk.payload.length);
            sofar += chunk.payload.length;
        }

        return chunks.get(0).withPayload(reassembly);
    }
}
