/*
 * Copyright (c) 2021-2022 Minekube. https://minekube.com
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
 * @author Minekube
 * @link https://github.com/minekube/connect-java
 */

package com.minekube.connect.network.netty;

import com.google.common.base.Preconditions;
import com.minekube.connect.api.SimpleConnectApi;
import com.minekube.connect.api.logger.ConnectLogger;
import com.minekube.connect.api.player.ConnectPlayer;
import com.minekube.connect.bedrock.BedrockAdmissionCoordinator;
import com.minekube.connect.tunnel.TunnelConn;
import com.minekube.connect.tunnel.Tunneler;
import com.minekube.connect.watch.SessionProposal;
import com.minekube.connect.watch.SessionProposal.State;
import io.grpc.protobuf.StatusProto;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.DefaultEventLoopGroup;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.unix.PreferredDirectByteBufAllocator;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import minekube.connect.v1alpha1.WatchServiceOuterClass.Player;
import minekube.connect.v1alpha1.WatchServiceOuterClass.Session;
import minekube.connect.v1alpha1.WatchServiceOuterClass.SessionProtocol;
import org.jetbrains.annotations.NotNull;

/**
 * Manages a Minecraft Java session over our LocalChannel implementation.
 */
public final class LocalSession {
    private static final int CONNECTION_TIMEOUT = (int) Duration.ofSeconds(10).toMillis();

    private static DefaultEventLoopGroup DEFAULT_EVENT_LOOP_GROUP;
    private static EventLoopGroup PLATFORM_EVENT_LOOP_GROUP; // Platform-specific event loop group
    private static PreferredDirectByteBufAllocator PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR = null;

    private final ConnectLogger logger;
    private final SimpleConnectApi api;
    private final Tunneler tunneler;
    private final SocketAddress targetAddress; // The server we are connecting to
    private final SessionProposal sessionProposal;
    private final BedrockAdmissionCoordinator admissionCoordinator;

    private final AtomicBoolean connectOnce = new AtomicBoolean();

    public LocalSession(
            ConnectLogger logger,
            SimpleConnectApi api,
            Tunneler tunneler,
            SocketAddress targetAddress,
            SessionProposal sessionProposal) {
        this(logger, api, tunneler, targetAddress, sessionProposal, null);
    }

    public LocalSession(
            ConnectLogger logger,
            SimpleConnectApi api,
            Tunneler tunneler,
            SocketAddress targetAddress,
            SessionProposal sessionProposal,
            BedrockAdmissionCoordinator admissionCoordinator) {
        this.logger = logger;
        this.api = api;
        this.tunneler = tunneler;
        this.targetAddress = targetAddress;
        this.sessionProposal = sessionProposal;
        this.admissionCoordinator = admissionCoordinator;
    }

    /**
     * Returns connection {@link Context} of a channel if available.
     *
     * @param channel the channel
     * @return the session context of a connection if available
     */
    public static Optional<Context> context(Channel channel) {
        if (channel instanceof ChannelWrapper) {
            return Optional.of(((ChannelWrapper) channel).getContext());
        }
        if (channel instanceof LocalChannelWrapper) {
            return Optional.of(((LocalChannelWrapper) channel).wrapper().getContext());
        }
        return Optional.empty();
    }

    /**
     * See {@link LocalSession#context(Channel)}
     */
    public static void context(Channel channel, Consumer<Context> ifPresent) {
        context(channel).ifPresent(ifPresent);
    }

    public void connect() {
        if (sessionProposal.getState() != State.ACCEPTED) {
            throw new IllegalStateException("Session proposal has already been rejected.");
        }
        if (!connectOnce.compareAndSet(false, true)) {
            throw new IllegalStateException("Connection has already been connected.");
        }

        ConnectPlayer stagedPlayer = null;
        try {
            stagedPlayer = admissionCoordinator == null
                    ? BedrockAdmissionCoordinator.playerFor(sessionProposal.getSession())
                    : admissionCoordinator.stage(sessionProposal);
            connect(stagedPlayer);
        } catch (RuntimeException | Error e) {
            if (admissionCoordinator != null) {
                if (stagedPlayer == null) {
                    admissionCoordinator.discard(sessionProposal);
                } else {
                    admissionCoordinator.discard(stagedPlayer);
                }
            }
            throw e;
        }
    }

    private void connect(ConnectPlayer stagedPlayer) {
        final Context context = new Context(
                stagedPlayer,
                createAddress(sessionProposal.getSession().getPlayer().getAddr()),
                sessionProposal,
                sessionProposal.getEndpointId(),
                sessionProposal.getEndpointOrgId(),
                sessionProposal.getProtocol(),
                sessionProposal.getAdmissionToken());

        // Use platform-specific event loop if available (e.g., BungeeCord's event loops)
        // Otherwise fall back to default event loop group
        EventLoopGroup eventLoopGroup;
        if (PLATFORM_EVENT_LOOP_GROUP != null) {
            eventLoopGroup = PLATFORM_EVENT_LOOP_GROUP;
        } else {
            if (DEFAULT_EVENT_LOOP_GROUP == null) {
                DEFAULT_EVENT_LOOP_GROUP = new DefaultEventLoopGroup();
            }
            eventLoopGroup = DEFAULT_EVENT_LOOP_GROUP;
        }

        final Bootstrap bootstrap = new Bootstrap();
        bootstrap.channel(LocalChannelWithSessionContext.class)
                .handler(new ChannelInitializer<LocalChannelWithSessionContext>() {
                    @Override
                    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause)
                            throws Exception {
                        LocalSession.this.exceptionCaught(cause, context.player);
                        super.exceptionCaught(ctx, cause);
                    }

                    @Override
                    public void initChannel(@NotNull LocalChannelWithSessionContext channel) {
                        channel.setContext(context);
                        ChannelPipeline pipeline = channel.pipeline();
                        pipeline.addLast("connect-tunnel", new LocalChannelInboundHandler(
                                context, logger, tunneler, api, admissionCoordinator
                        ));
                    }
                })
                .group(eventLoopGroup)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, CONNECTION_TIMEOUT);

        if (PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR != null) {
            bootstrap.option(ChannelOption.ALLOCATOR, PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR);
        }

        logger.debug("Connecting {} to local downstream server {}",
                logPlayer(context), targetAddress);
        bootstrap
                .remoteAddress(targetAddress)
                .connect()
                .addListener((future) -> {
                    if (!future.isSuccess()) {
                        exceptionCaught(future.cause(), context.player);
                        return;
                    }
                    try {
                        ConnectPlayer displaced = api.addPlayer(context.player);
                        if (admissionCoordinator != null && displaced != null && displaced != context.player) {
                            admissionCoordinator.discard(displaced);
                        }
                    } catch (RuntimeException | Error e) {
                        exceptionCaught(e, context.player);
                    }
                });
    }

    private static String logPlayer(Context context) {
        return context.sessionProposal.hasBedrockPrincipalV2()
                ? "<bedrock-principal-v2>"
                : context.player.getUsername();
    }

    private void exceptionCaught(Throwable cause, ConnectPlayer player) {
        if (admissionCoordinator != null) {
            admissionCoordinator.discard(player);
        }
        logger.warn("Connect local session failed (category={})", cause.getClass().getSimpleName());
        // Reject session proposal in case we are still able to.
        sessionProposal.reject(StatusProto.fromThrowable(cause));
    }

    /**
     * Sets the platform-specific event loop group to be used for LocalSession connections.
     * This should be called by platform injectors (e.g., BungeeInjector) to ensure
     * LocalSession uses the same event loops as the platform.
     *
     * @param eventLoopGroup the platform's event loop group
     */
    public static void setPlatformEventLoopGroup(EventLoopGroup eventLoopGroup) {
        PLATFORM_EVENT_LOOP_GROUP = eventLoopGroup;
    }

    /**
     * Should only be called when direct ByteBufs should be preferred. At this moment, this should
     * only be called on BungeeCord.
     */
    public static void createDirectByteBufAllocator() {
        if (PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR == null) {
            PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR = new PreferredDirectByteBufAllocator();
            PREFERRED_DIRECT_BYTE_BUF_ALLOCATOR.updateAllocator(ByteBufAllocator.DEFAULT);
        }
    }

    /**
     * Every {@link LocalSession} attaches connection context to a {@link Channel} and can be
     * extracted using {@link LocalSession#context(Channel)}.
     */
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    @Getter
    public static class Context {
        final @NotNull ConnectPlayer player;
        final @NotNull InetSocketAddress spoofedAddress; // real client address
        final @NotNull SessionProposal sessionProposal;
        final @NotNull String endpointId;
        final @NotNull String endpointOrgId;
        final @NotNull SessionProtocol protocol;
        final com.minekube.connect.bedrock.BedrockAdmissionCoordinator.AdmissionToken admissionToken;

        AtomicReference<TunnelConn> tunnelConn = new AtomicReference<>(null);

        /**
         * First close cause recorded for this session, and whether the tunnel had ever opened
         * at that moment. Snapshotted by {@link #noteClose(String)} before any close path clears
         * {@link #tunnelConn}, so the diagnostic does not depend on which event loop wins.
         */
        @Getter(lombok.AccessLevel.NONE)
        private final AtomicReference<String> closeInitiator = new AtomicReference<>();

        @Getter(lombok.AccessLevel.NONE)
        private final AtomicReference<String> closeCaller = new AtomicReference<>();

        @Getter(lombok.AccessLevel.NONE)
        private final AtomicBoolean tunnelOpenedAtClose = new AtomicBoolean();

        /**
         * Records the first close cause. Idempotent: the first caller wins because it is the
         * cause, later close paths (e.g. a closeFuture listener racing channelInactive) observe
         * an already-closing session.
         */
        void noteClose(String initiator) {
            if (closeInitiator.compareAndSet(null, initiator)) {
                TunnelConn tunnelConn = this.tunnelConn.get();
                tunnelOpenedAtClose.set(tunnelConn != null && tunnelConn.opened());
            }
        }

        /**
         * Remembers the code that closes the server's end of the channel, called from within that
         * close. The first one that can be named wins: it is the cause.
         */
        void noteCloseCaller() {
            if (closeCaller.get() == null) {
                String caller = CloseCaller.describe();
                if (!caller.isEmpty()) {
                    closeCaller.compareAndSet(null, caller);
                }
            }
        }

        /** Who closed the server's end, or "unknown". Only meaningful for a local close. */
        String closeCaller() {
            String caller = closeCaller.get();
            return caller != null ? caller : "unknown";
        }

        String closeInitiator() {
            String initiator = closeInitiator.get();
            return initiator != null ? initiator : LocalChannelInboundHandler.CLOSE_INITIATOR_LOCAL_CHANNEL;
        }

        boolean tunnelOpenedAtClose() {
            return tunnelOpenedAtClose.get();
        }

        boolean tunnelStreamClosedFirst() {
            return closeInitiator().startsWith("tunnel_");
        }
    }

    private static InetSocketAddress createAddress(String addr) {
        Preconditions.checkNotNull(addr, "player address must not be null");
        Preconditions.checkArgument(!addr.isEmpty(), "player address must not be empty");
        InetSocketAddress address = new InetSocketAddress(addr, 0);
        Preconditions.checkArgument(!address.isUnresolved(),
                "invalid player address (must not contain a port): %s", addr);
        return address;
    }
}
