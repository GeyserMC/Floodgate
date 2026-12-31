/*
 * Copyright (c) 2019-2022 GeyserMC. http://geysermc.org
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 * @author GeyserMC
 * @link https://github.com/GeyserMC/Floodgate
 */

package com.minekube.connect.network.netty;

import com.google.rpc.Code;
import com.google.rpc.Status;
import com.minekube.connect.api.SimpleConnectApi;
import com.minekube.connect.api.logger.ConnectLogger;
import com.minekube.connect.bedrock.BedrockAdmissionCoordinator;
import com.minekube.connect.network.netty.LocalSession.Context;
import com.minekube.connect.tunnel.TunnelConn;
import com.minekube.connect.tunnel.Tunneler;
import io.grpc.protobuf.StatusProto;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import java.util.concurrent.atomic.AtomicLong;
import org.jetbrains.annotations.NotNull;

public class LocalChannelInboundHandler extends SimpleChannelInboundHandler<ByteBuf> {
    private static final String FORCE_TUNNEL_SERVICE_ADDR = System.getenv(
            "CONNECT_FORCE_TUNNEL_SERVICE_ADDR");
    /** Player-safe rejection for a session the tunnel service already abandoned. */
    private static final Status SESSION_ABANDONED_STATUS = Status.newBuilder()
            .setCode(Code.UNAVAILABLE_VALUE)
            .setMessage("session is no longer available at the tunnel service")
            .build();

    // Bounded close initiators, valid in the channelInactive diagnostic.
    static final String CLOSE_INITIATOR_TUNNEL_STREAM = "tunnel_stream";
    static final String CLOSE_INITIATOR_TUNNEL_REFUSED = "tunnel_refused";
    static final String CLOSE_INITIATOR_LOCAL_EXCEPTION = "local_exception";
    static final String CLOSE_INITIATOR_LOCAL_CHANNEL = "local_channel";

    private final Context context;
    private final ConnectLogger logger;
    private final Tunneler tunneler;
    private final SimpleConnectApi api;
    private final BedrockAdmissionCoordinator admissionCoordinator;
    private final AtomicLong backendToTunnelPackets = new AtomicLong();
    private final AtomicLong backendToTunnelBytes = new AtomicLong();
    private TunnelConn tunnelConn;

    public LocalChannelInboundHandler(
            Context context,
            ConnectLogger logger,
            Tunneler tunneler,
            SimpleConnectApi api) {
        this(context, logger, tunneler, api, null);
    }

    public LocalChannelInboundHandler(
            Context context,
            ConnectLogger logger,
            Tunneler tunneler,
            SimpleConnectApi api,
            BedrockAdmissionCoordinator admissionCoordinator) {
        this.context = context;
        this.logger = logger;
        this.tunneler = tunneler;
        this.api = api;
        this.admissionCoordinator = admissionCoordinator;
    }

    public static void onChannelClosed(Context context,
                                       SimpleConnectApi api,
                                       ConnectLogger logger
    ) {
        onChannelClosed(context, api, logger, null);
    }

    public static void onChannelClosed(
            Context context,
            SimpleConnectApi api,
            ConnectLogger logger,
            BedrockAdmissionCoordinator admissionCoordinator) {
        // Surround with try-catch to prevent exceptions when server shutdown and classes are unloaded before
        // we could use them.
        try {
            // The Paper-facing (child) channel's closeFuture listener runs on another event loop
            // than channelInactive; record the initiator and snapshot opened() before clearing
            // the reference so a listener-first race cannot invert the diagnostic.
            context.noteClose(CLOSE_INITIATOR_LOCAL_CHANNEL);
            TunnelConn tunnelConn = context.getTunnelConn().getAndSet(null);
            if (tunnelConn != null) {
                tunnelConn.close();
            }

            if (admissionCoordinator != null) {
                admissionCoordinator.discard(context.getPlayer());
            }

            if (api.setPendingRemove(context.getPlayer())) {
                if (!context.getSessionProposal().hasBedrockPrincipalV2()
                        && !context.getPlayer().getUsername().isEmpty()) { // might be just a ping request
                    logger.translatedInfo("connect.ingame.disconnect_name",
                            context.getPlayer().getUsername());
                }
            }

            Status reason = Status.newBuilder()
                    .setCode(Code.UNKNOWN_VALUE)
                    .setMessage("local connection closed")
                    .build();

            rejectProposal(context, reason);
        } catch (Throwable ignored) {
        }
    }

    static void rejectProposal(Context context, Status reason) {
        // Reject session proposal if the tunnel was never opened.
        // Helps to prevent confusion by the watch & tunnel services
        // since a session proposal is automatically accepted a when
        // we opened the tunnel, so we should not send a reject after it.
        TunnelConn tunnelConn = context.getTunnelConn().get();
        if (tunnelConn == null || !tunnelConn.opened()) {
            context.getSessionProposal().reject(reason);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        context.noteClose(CLOSE_INITIATOR_LOCAL_EXCEPTION);
        logger.warn("Connect local backend channel exception player={} session={} local={} remote={} "
                        + "backendToTunnelPackets={} backendToTunnelBytes={} cause={}",
                playerName(), sessionId(), ctx.channel().localAddress(), ctx.channel().remoteAddress(),
                backendToTunnelPackets.get(), backendToTunnelBytes.get(), cause.toString());
        if (admissionCoordinator != null) {
            admissionCoordinator.discard(context.getPlayer());
        }
        // Reject session proposal in case we are still able to and connection was stopped very early.
        rejectProposal(context, StatusProto.fromThrowable(cause));
        ctx.close();
        super.exceptionCaught(ctx, cause);
    }

    private String tunnelSvcAddr() {
        if (FORCE_TUNNEL_SERVICE_ADDR != null && !FORCE_TUNNEL_SERVICE_ADDR.isEmpty()) {
            return FORCE_TUNNEL_SERVICE_ADDR;
        }
        return context.getSessionProposal().getSession().getTunnelServiceAddr();
    }

    @Override
    public void channelActive(@NotNull ChannelHandlerContext ctx) throws Exception {
        logger.debug("Connect local backend channel active player={} session={} local={} remote={}",
                playerName(), sessionId(), ctx.channel().localAddress(), ctx.channel().remoteAddress());
        SessionAwareTunnelHandler handler = new SessionAwareTunnelHandler(ctx.channel());
        try {
            // Start tunnel from downstream server -> upstream TunnelService
            if (FORCE_TUNNEL_SERVICE_ADDR != null && !FORCE_TUNNEL_SERVICE_ADDR.isEmpty()) {
                tunnelConn = tunneler.tunnel(
                        tunnelSvcAddr(),
                        context.getSessionProposal().getSession().getId(),
                        handler
                );
            } else {
                tunnelConn = tunneler.tunnel(
                        context.getSessionProposal().getSession(),
                        handler
                );
            }
        } catch (Tunneler.SessionAbandonedException e) {
            // The tunnel service already gave up on this session (its pending entry was released
            // and is never re-armed), so the dial could only be answered with "not found" again.
            // Reject locally with a player-safe status instead of leaving the player hanging.
            context.noteClose(CLOSE_INITIATOR_TUNNEL_REFUSED);
            logger.info("Skipping tunnel dial for player={} session={} because the tunnel service "
                            + "already abandoned the session",
                    playerName(), sessionId());
            rejectProposal(context, SESSION_ABANDONED_STATUS);
            ctx.close();
            return;
        }
        context.tunnelConn.set(tunnelConn);
        super.channelActive(ctx);
    }

    /**
     * Latches the session as abandoned when the tunnel service refuses the upgrade because it no
     * longer knows the session, so no later delivery of the same session id dials again, and the
     * local session is torn down with a player-safe status instead of an internal error.
     */
    private final class SessionAwareTunnelHandler extends TunnelHandler {
        private SessionAwareTunnelHandler(Channel downstreamServerConn) {
            super(logger, downstreamServerConn, playerName(), sessionId());
        }

        @Override
        public void onSessionAbandoned(int httpStatus) {
            context.noteClose(CLOSE_INITIATOR_TUNNEL_REFUSED);
            tunneler.dialGuard().abandon(sessionId());
            rejectProposal(context, SESSION_ABANDONED_STATUS);
            logger.info("Tunnel service no longer knows player={} session={} (status={}); "
                    + "not retrying the dial", playerName(), sessionId(), httpStatus);
            super.onClose();
        }

        @Override
        public void onClose() {
            // First-wins: records that the tunnel stream was the cause of the close, with an
            // opened() snapshot taken before any close path clears context.tunnelConn.
            context.noteClose(CLOSE_INITIATOR_TUNNEL_STREAM);
            super.onClose();
        }
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, ByteBuf buf) {
        int readableBytes = buf.readableBytes();
        backendToTunnelPackets.incrementAndGet();
        backendToTunnelBytes.addAndGet(readableBytes);
        byte[] data = ByteBufUtil.getBytes(buf, buf.readerIndex(), buf.readableBytes(), true);
        // downstream server -> local session server -> TunnelService
        tunnelConn.write(data);
    }

    @Override
    public void channelInactive(@NotNull ChannelHandlerContext ctx) throws Exception {
        // Record a local initiator if none was recorded first (tunnel stream close, tunnel
        // refusal, exception) so the diagnostic is decided by the first cause, not by whichever
        // event loop logs first.
        context.noteClose(CLOSE_INITIATOR_LOCAL_CHANNEL);
        // Always logged at INFO: the local backend channel going inactive is the observer-visible
        // end of a session (silent for bedrock-principal-v2, whose disconnect_name is skipped).
        // closedBy names the server or plugin code behind a local_channel close.
        // closeInitiator names the first cause; tunnelOpened is snapshotted at that moment and
        // tunnelStreamClosed is derived from the initiator, so a closeFuture listener racing
        // channelInactive cannot turn a local close into tunnelStreamClosed=true/tunnelOpened=false.
        logger.info("Connect local backend channel inactive player={} session={} local={} remote={} "
                        + "backendToTunnelPackets={} backendToTunnelBytes={} tunnelOpened={} "
                        + "tunnelStreamClosed={} closeInitiator={} closedBy={}",
                playerName(), sessionId(), ctx.channel().localAddress(), ctx.channel().remoteAddress(),
                backendToTunnelPackets.get(), backendToTunnelBytes.get(),
                context.tunnelOpenedAtClose(), context.tunnelStreamClosedFirst(), context.closeInitiator(),
                CLOSE_INITIATOR_LOCAL_CHANNEL.equals(context.closeInitiator()) ? context.closeCaller() : "-");
        onChannelClosed(context, api, logger, admissionCoordinator);
        super.channelInactive(ctx);
    }

    private String playerName() {
        return context.getSessionProposal().hasBedrockPrincipalV2()
                ? "<bedrock-principal-v2>"
                : context.getPlayer().getUsername();
    }

    private String sessionId() {
        return context.getSessionProposal().getSession().getId();
    }
}
