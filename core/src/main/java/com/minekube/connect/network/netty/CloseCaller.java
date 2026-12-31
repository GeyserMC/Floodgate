package com.minekube.connect.network.netty;

import java.net.URL;
import java.security.CodeSource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Names the code that is closing a channel right now, for the close diagnostic.
 *
 * <p>The server and every plugin on it share the player's channel, and any of them can close it
 * without a message. The jar a class came from tells which one did.
 */
final class CloseCaller {
    private static final int MAX_FRAMES = 6;
    private static final StackWalker STACK =
            StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    private CloseCaller() {
    }

    /**
     * The calling methods with their jars, innermost first. Empty if only Netty is on the stack,
     * as when a close was handed to the event loop from another thread. Never throws: closing
     * must go on whatever happens here.
     */
    static String describe() {
        try {
            List<Class<?>> own = List.of(
                    CloseCaller.class, ChannelWrapper.class, LocalChannelWrapper.class, LocalSession.Context.class);
            return STACK.walk(frames -> frames
                    .filter(frame -> !own.contains(frame.getDeclaringClass()))
                    .filter(frame -> !isPlumbing(frame.getClassName()))
                    .limit(MAX_FRAMES)
                    .map(frame -> frame.getClassName() + "." + frame.getMethodName()
                            + "(" + jarOf(frame.getDeclaringClass()) + ")")
                    .collect(Collectors.joining(" < ")));
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean isPlumbing(String className) {
        return className.startsWith("io.netty.")
                || className.startsWith("java.")
                || className.startsWith("jdk.")
                || className.startsWith("sun.");
    }

    /** Only the file name: where it lies on the operator's disk is nobody's business. */
    private static String jarOf(Class<?> type) {
        CodeSource source = type.getProtectionDomain().getCodeSource();
        URL location = source == null ? null : source.getLocation();
        if (location == null) {
            return "unknown";
        }
        String path = location.getPath().replaceAll("[!/]+$", "");
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
