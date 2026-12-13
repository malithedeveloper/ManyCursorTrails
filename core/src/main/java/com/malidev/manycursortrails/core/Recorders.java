package com.malidev.manycursortrails.core;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Notices recording and streaming programs by their process names. The process list is read on a thread of its own every few seconds. */
final class Recorders {
    /** Program names in lower case, without ".exe". */
    static final Set<String> KNOWN = new HashSet<String>(Arrays.asList(
        "obs", "obs64", "obs32", "streamlabs obs", "streamlabs desktop", "xsplit.core", "twitch studio", "prismlivestudio",
        "vmix", "vmix64", "bdcam", "fraps", "dxtory", "camrecorder", "medal",
        "simplescreenrecorder", "gpu-screen-recorder", "wf-recorder", "kooha", "peek", "vokoscreenng", "kazam"));
    private static volatile boolean running;
    private static Thread thread;

    private Recorders() {}

    /** Whether one of the programs runs. The first call starts watching and answers false. */
    static boolean running() {
        if (thread == null) start();
        return running;
    }

    private static synchronized void start() {
        if (thread != null) return;
        thread = new Thread(new Runnable() {
            @Override public void run() {
                while (true) {
                    running = any(processNames());
                    try {
                        Thread.sleep(3000);
                    } catch (InterruptedException stop) {
                        return;
                    }
                }
            }
        }, Core.NAME + " recorder check");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    static boolean any(List<String> commands) {
        for (String command : commands) if (matches(command)) return true;
        return false;
    }

    /** Whether a command line or path names one of the programs. */
    static boolean matches(String command) {
        String name = command.trim().replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (name.endsWith(".exe")) name = name.substring(0, name.length() - 4);
        if (KNOWN.contains(name) || Options.EXTRA_RECORDERS.contains(name)) return true;
        // Linux shortens process names to 15 characters in some lists.
        if (name.length() == 15) for (String known : KNOWN) if (known.startsWith(name)) return true;
        return false;
    }

    /** The path or name of every process, as far as the system shows them. */
    private static List<String> processNames() {
        List<String> names = new ArrayList<String>();
        try {
            // ProcessHandle exists from Java 9; Minecraft 1.16 and older may run on Java 8.
            Class<?> handle = Class.forName("java.lang.ProcessHandle");
            Method info = handle.getMethod("info"), command = Class.forName("java.lang.ProcessHandle$Info").getMethod("command");
            Object[] all = ((java.util.stream.Stream<?>) handle.getMethod("allProcesses").invoke(null)).toArray();
            for (Object process : all) {
                Optional<?> path = (Optional<?>) command.invoke(info.invoke(process));
                if (path.isPresent()) names.add((String) path.get());
            }
            return names;
        } catch (ReflectiveOperationException | RuntimeException java8) {
            names.clear();
        }
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        try {
            Process list = new ProcessBuilder(windows ? new String[] {"tasklist", "/fo", "csv", "/nh"} : new String[] {"ps", "-axo", "comm="})
                .redirectErrorStream(true).start();
            BufferedReader in = new BufferedReader(new InputStreamReader(list.getInputStream(), StandardCharsets.UTF_8));
            for (String line; (line = in.readLine()) != null; ) names.add(windows && line.startsWith("\"") ? line.substring(1, Math.max(1, line.indexOf('"', 1))) : line);
            in.close();
        } catch (java.io.IOException | RuntimeException unavailable) {
            // Without a process list nothing counts as recording.
        }
        return names;
    }
}
