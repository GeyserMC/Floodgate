package com.minekube.connect.network.netty;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.rpc.Status;
import com.minekube.connect.api.SimpleConnectApi;
import com.minekube.connect.api.logger.ConnectLogger;
import com.minekube.connect.api.player.ConnectPlayer;
import com.minekube.connect.bedrock.BedrockAdmissionCoordinator;
import com.minekube.connect.tunnel.TunnelConn;
import com.minekube.connect.tunnel.Tunneler;
import com.google.protobuf.ByteString;
import com.minekube.connect.watch.SessionProposal;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Constructor;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import minekube.connect.v1alpha1.WatchServiceOuterClass.Authentication;
import minekube.connect.v1alpha1.WatchServiceOuterClass.GameProfile;
import minekube.connect.v1alpha1.WatchServiceOuterClass.Player;
import minekube.connect.v1alpha1.WatchServiceOuterClass.Session;
import minekube.connect.v1alpha1.WatchServiceOuterClass.SessionProtocol;
import org.junit.jupiter.api.Test;

/**
 * The local backend channel (connect-spigot's in-JVM channel to Paper) going inactive is the
 * closing party identified for the silent post-placement Bedrock closes (funcrafts 2026-12;
 * t_dd6ae66d). At default logging that close left <em>no</em> connector trace: the only INFO line
 * in {@code channelInactive} was gated behind {@code logger.isDebug()}, and the
 * {@code connect.ingame.disconnect_name} message is skipped for bedrock-principal-v2 sessions, so
 * an operator saw "A verified Bedrock principal v2 session joined" and then silence.
 *
 * <p>The line must therefore (a) be emitted at default logging and (b) say whether the connector's
 * tunnel stream had already closed when the local channel went inactive, which is the discriminator
 * between a tunnel/edge-initiated close ({@code tunnelStreamClosed=true}) and a local channel that
 * went inactive on its own first ({@code tunnelStreamClosed=false}).
 */
class LocalChannelInboundHandlerCloseLogTest {
    private final RecordingLogger logger = new RecordingLogger();
    private final AtomicReference<TunnelConn.Handler> tunnelHandler = new AtomicReference<>();
    private final List<Status> rejections = new CopyOnWriteArrayList<>();
    private LocalSession.Context context;
    private SimpleConnectApi api;

    @Test
    void localChannelCloseBeforeTunnelStreamCloseIsLoggedAtInfoByDefault() throws Exception {
        EmbeddedChannel channel = startSession();
        try {
            // The local channel goes inactive while the tunnel stream is still open: the
            // connector itself has not closed the tunnel yet and the tunnel handler has seen no
            // close. This is the shape that must be attributable from the connector console.
            channel.close();
            channel.runPendingTasks();

            List<String> lines = logger.matching("Connect local backend channel inactive");
            assertFalse(lines.isEmpty(),
                    "local backend channel close must be logged at INFO without debug: " + logger.all());
            String line = lines.get(lines.size() - 1);
            assertTrue(line.contains("player=<bedrock-principal-v2>"), line);
            assertTrue(line.contains("session=session-1"), line);
            assertTrue(line.contains("tunnelOpened=true"), line);
            assertTrue(line.contains("tunnelStreamClosed=false"), line);
            assertFalse(rejections.isEmpty(), "the session must still be rejected on close");
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    void tunnelStreamCloseFirstIsLoggedAtInfoByDefault() throws Exception {
        EmbeddedChannel channel = startSession();
        try {
            // The tunnel stream closes first (edge/tunnel-initiated); the connector then closes
            // the local backend channel from TunnelHandler.onClose.
            assertNotNull(tunnelHandler.get(), "channelActive must have dialled the tunnel");
            tunnelHandler.get().onClose();
            channel.runPendingTasks();

            List<String> lines = logger.matching("Connect local backend channel inactive");
            assertFalse(lines.isEmpty(),
                    "local backend channel close must be logged at INFO without debug: " + logger.all());
            String line = lines.get(lines.size() - 1);
            assertTrue(line.contains("tunnelOpened=true"), line);
            assertTrue(line.contains("tunnelStreamClosed=true"), line);
            assertTrue(line.contains("closeInitiator=tunnel_stream"), line);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * Reporter shape on connect-spigot 0.16.2 (session dcqi0sb4tijs2b7qhqjg): the local backend
     * channel line printed {@code tunnelOpened=false tunnelStreamClosed=true} for a session whose
     * tunnel had in fact opened and carried 53 packets. The Paper-facing (child) channel's
     * closeFuture listener (AddonManagerAddon → SpigotDataAddon.onChannelClosed) runs on a
     * different event loop than this handler's {@code channelInactive}: when the listener wins
     * the race it clears {@code context.tunnelConn} and closing the tunnel latches
     * {@code tunnelStreamClosed} before {@code channelInactive} logs, inverting both fields for a
     * local-side close. The close diagnostic must record the first initiator and snapshot
     * {@code opened()} before the tunnel reference is cleared.
     */
    @Test
    void localCloseWhoseCloseFutureClearsTunnelConnFirstStillReportsTunnelOpened() throws Exception {
        EmbeddedChannel channel = startSession();
        try {
            // Child channel closes first; its closeFuture listener calls onChannelClosed before
            // this channel's channelInactive runs (the race that produced the reporter's line).
            LocalChannelInboundHandler.onChannelClosed(context, api, logger);
            channel.close();
            channel.runPendingTasks();

            List<String> lines = logger.matching("Connect local backend channel inactive");
            assertFalse(lines.isEmpty(),
                    "local backend channel close must be logged at INFO without debug: " + logger.all());
            String line = lines.get(lines.size() - 1);
            assertTrue(line.contains("tunnelOpened=true"), line);
            assertTrue(line.contains("tunnelStreamClosed=false"), line);
            assertTrue(line.contains("closeInitiator=local_channel"), line);
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private EmbeddedChannel startSession() throws Exception {
        Session session = bedrockV2Session();
        SessionProposal proposal = new SessionProposal(session, rejections::add);
        ConnectPlayer player = BedrockAdmissionCoordinator.playerFor(session);

        Constructor<LocalSession.Context> constructor = LocalSession.Context.class.getDeclaredConstructor(
                ConnectPlayer.class,
                InetSocketAddress.class,
                SessionProposal.class,
                String.class,
                String.class,
                SessionProtocol.class,
                BedrockAdmissionCoordinator.AdmissionToken.class);
        constructor.setAccessible(true);
        context = constructor.newInstance(
                player,
                new InetSocketAddress("198.51.100.7", 0),
                proposal,
                "endpoint",
                "org",
                SessionProtocol.SESSION_PROTOCOL_UNSPECIFIED,
                null);

        TunnelConn tunnelConn = mock(TunnelConn.class);
        when(tunnelConn.opened()).thenReturn(true);
        doAnswer(invocation -> {
            // WebSocketTunnelTransport.TunnelConn.close() synchronously runs handlerOnClose().
            TunnelConn.Handler handler = tunnelHandler.get();
            if (handler != null) {
                handler.onClose();
            }
            return null;
        }).when(tunnelConn).close();
        Tunneler tunneler = mock(Tunneler.class);
        when(tunneler.tunnel(any(Session.class), any(TunnelConn.Handler.class))).thenAnswer(invocation -> {
            tunnelHandler.set(invocation.getArgument(1));
            return tunnelConn;
        });

        api = new SimpleConnectApi(logger);
        assertFalse(logger.isDebug(), "this test asserts the default (non-debug) logging path");
        return new EmbeddedChannel(
                new LocalChannelInboundHandler(context, logger, tunneler, api, null));
    }

    private static Session bedrockV2Session() {
        return Session.newBuilder()
                .setId("session-1")
                .setAuth(Authentication.getDefaultInstance())
                .setSignedBedrockPrincipalV2(ByteString.copyFromUtf8("signed-bedrock-principal-v2"))
                .setPlayer(Player.newBuilder()
                        .setAddr("198.51.100.7")
                        .setProfile(GameProfile.newBuilder()
                                .setId("00000000-0000-0000-0000-000000000001")
                                .setName("BedrockPlayer")))
                .build();
    }

    private static final class RecordingLogger implements ConnectLogger {
        private final List<String> infos = new CopyOnWriteArrayList<>();

        @Override
        public void error(String message, Object... args) {
            // not asserted
        }

        @Override
        public void error(String message, Throwable throwable, Object... args) {
            // not asserted
        }

        @Override
        public void warn(String message, Object... args) {
            // not asserted
        }

        @Override
        public void info(String message, Object... args) {
            infos.add(format(message, args));
        }

        @Override
        public void translatedInfo(String message, Object... args) {
            infos.add(format(message, args));
        }

        @Override
        public void debug(String message, Object... args) {
            // not asserted
        }

        @Override
        public void trace(String message, Object... args) {
            // not asserted
        }

        @Override
        public void enableDebug() {
        }

        @Override
        public void disableDebug() {
        }

        @Override
        public boolean isDebug() {
            return false;
        }

        List<String> matching(String prefix) {
            List<String> matched = new ArrayList<>();
            for (String line : infos) {
                if (line.startsWith(prefix)) {
                    matched.add(line);
                }
            }
            return matched;
        }

        List<String> all() {
            return new ArrayList<>(infos);
        }

        private static String format(String message, Object... args) {
            if (args == null || args.length == 0) {
                return message;
            }
            StringBuilder out = new StringBuilder();
            int arg = 0;
            int from = 0;
            int at;
            while ((at = message.indexOf("{}", from)) != -1) {
                out.append(message, from, at);
                out.append(arg < args.length ? String.valueOf(args[arg]) : "{}");
                arg++;
                from = at + 2;
            }
            out.append(message.substring(from));
            return out.toString();
        }
    }
}
