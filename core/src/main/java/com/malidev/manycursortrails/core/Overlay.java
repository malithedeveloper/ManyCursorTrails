package com.malidev.manycursortrails.core;

import com.sun.jna.Memory;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import com.sun.jna.WString;

/**
 * A see-through window on top of the game window that Windows leaves out of every capture: screenshots, recordings
 * and streams show the game without it. The trail is drawn into it on the processor, so this works the same on every
 * Minecraft version that ships JNA (1.12 and newer). Needs Windows 10 version 2004 or newer.
 *
 * Every call happens on the render thread, which also runs the game window's message loop and so serves this window.
 */
final class Overlay {
    private static final int WS_POPUP = 0x80000000, WS_EX_LAYERED = 0x80000, WS_EX_TRANSPARENT = 0x20, WS_EX_TOOLWINDOW = 0x80,
        WS_EX_NOACTIVATE = 0x8000000, WDA_EXCLUDEFROMCAPTURE = 0x11, SW_HIDE = 0, SW_SHOWNOACTIVATE = 4, ULW_ALPHA = 2;
    private static final WString CLASS = new WString("ManyCursorTrailsOverlay");
    private static NativeLibrary user32, gdi32, kernel32;
    private static boolean classReady;

    private final Pointer owner, window, screenDc, memoryDc;
    private final Memory point = new Memory(8), size = new Memory(8), origin = new Memory(8), blend = new Memory(4), bitmapInfo = new Memory(44),
        bitsOut = new Memory(8);
    private Pointer bitmap, bits;
    private int bitmapWidth, bitmapHeight;
    private volatile boolean shown;
    private volatile long drawnAt;

    private Overlay(Pointer owner, Pointer window) {
        this.owner = owner;
        this.window = window;
        screenDc = user32.getFunction("GetDC").invokePointer(new Object[] {null});
        memoryDc = gdi32.getFunction("CreateCompatibleDC").invokePointer(new Object[] {screenDc});
        origin.setLong(0, 0);
        blend.setInt(0, 255 << 16 | 1 << 24); // AC_SRC_OVER, no flags, full opacity, AC_SRC_ALPHA
        // A watchdog: the game calls in only while a screen is open, so the window hides itself once the calls stop.
        Thread watch = new Thread(new Runnable() {
            @Override public void run() {
                while (user32.getFunction("IsWindow").invokeInt(new Object[] {Overlay.this.window}) != 0) {
                    if (shown && System.nanoTime() - drawnAt > 150_000_000L) {
                        shown = false;
                        user32.getFunction("ShowWindowAsync").invokeInt(new Object[] {Overlay.this.window, SW_HIDE});
                    }
                    try {
                        Thread.sleep(50);
                    } catch (InterruptedException stop) {
                        return;
                    }
                }
            }
        }, Core.NAME + " overlay watch");
        watch.setDaemon(true);
        watch.start();
    }

    /** The game window, found as the active window of this process. Null while the game is not the active window. */
    private static Pointer gameWindow() {
        Pointer active = user32.getFunction("GetForegroundWindow").invokePointer(new Object[0]);
        if (active == null) return null;
        Memory process = new Memory(4);
        user32.getFunction("GetWindowThreadProcessId").invokeInt(new Object[] {active, process});
        return process.getInt(0) == kernel32.getFunction("GetCurrentProcessId").invokeInt(new Object[0]) ? active : null;
    }

    /** A new overlay over the game window, or null when there is no game window yet. Throws when this system cannot have one. */
    static Overlay create() {
        if (!System.getProperty("os.name", "").startsWith("Windows")) throw new UnsupportedOperationException("not Windows");
        if (user32 == null) {
            user32 = NativeLibrary.getInstance("user32");
            gdi32 = NativeLibrary.getInstance("gdi32");
            kernel32 = NativeLibrary.getInstance("kernel32");
        }
        Pointer owner = gameWindow();
        if (owner == null) return null;
        Pointer instance = kernel32.getFunction("GetModuleHandleW").invokePointer(new Object[] {null});
        if (!classReady) {
            // WNDCLASSEXW; the window procedure is the default one, since the window never handles input.
            boolean wide = com.sun.jna.Native.POINTER_SIZE == 8;
            Memory name = new Memory(2L * (CLASS.length() + 1));
            name.setWideString(0, CLASS.toString());
            Memory type = new Memory(wide ? 80 : 48);
            type.clear();
            type.setInt(0, (int) type.size());
            type.setPointer(8, user32.getFunction("DefWindowProcW"));
            type.setPointer(wide ? 24 : 20, instance);
            type.setPointer(wide ? 64 : 40, name);
            user32.getFunction("RegisterClassExW").invokeInt(new Object[] {type});
            classReady = true;
        }
        Pointer window = user32.getFunction("CreateWindowExW").invokePointer(new Object[] {WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE,
            CLASS, new WString(Core.NAME), WS_POPUP, 0, 0, 1, 1, owner, null, instance, null});
        if (window == null) throw new IllegalStateException("CreateWindowExW failed");
        if (user32.getFunction("SetWindowDisplayAffinity").invokeInt(new Object[] {window, WDA_EXCLUDEFROMCAPTURE}) == 0) {
            user32.getFunction("DestroyWindow").invokeInt(new Object[] {window});
            throw new UnsupportedOperationException("Windows older than 10 version 2004");
        }
        return new Overlay(owner, window);
    }

    /** Whether this overlay still sits on the active game window. */
    boolean valid() {
        if (user32.getFunction("IsWindow").invokeInt(new Object[] {owner}) == 0) return false;
        Pointer active = gameWindow();
        return active == null || active.equals(owner);
    }

    /** Shows the raster's pixels over the game window's client area. */
    void show(Raster raster) {
        int width = raster.width, height = raster.height;
        if (width > bitmapWidth || height > bitmapHeight) {
            if (bitmap != null) gdi32.getFunction("DeleteObject").invokeInt(new Object[] {bitmap});
            bitmapWidth = Math.max(bitmapWidth, width + 63 & ~63);
            bitmapHeight = Math.max(bitmapHeight, height + 63 & ~63);
            // BITMAPINFOHEADER of a top-down 32 bit picture.
            bitmapInfo.clear();
            bitmapInfo.setInt(0, 40);
            bitmapInfo.setInt(4, bitmapWidth);
            bitmapInfo.setInt(8, -bitmapHeight);
            bitmapInfo.setShort(12, (short) 1);
            bitmapInfo.setShort(14, (short) 32);
            bitmap = gdi32.getFunction("CreateDIBSection").invokePointer(new Object[] {memoryDc, bitmapInfo, 0, bitsOut, null, 0});
            if (bitmap == null) {
                bitmapWidth = bitmapHeight = 0;
                return;
            }
            bits = bitsOut.getPointer(0);
            gdi32.getFunction("SelectObject").invokePointer(new Object[] {memoryDc, bitmap});
        }
        for (int row = 0; row < height; row++) bits.write((long) row * bitmapWidth * 4, raster.pixels, row * width, width);
        // Rows past the drawn height keep old pixels, but the window shows only width by height of them.
        point.setLong(0, 0);
        user32.getFunction("ClientToScreen").invokeInt(new Object[] {owner, point});
        point.setInt(0, point.getInt(0) + raster.left);
        point.setInt(4, point.getInt(4) + raster.top);
        size.setInt(0, width);
        size.setInt(4, height);
        user32.getFunction("UpdateLayeredWindow").invokeInt(new Object[] {window, screenDc, point, size, memoryDc, origin, 0, blend, ULW_ALPHA});
        drawnAt = System.nanoTime();
        if (!shown) {
            shown = true;
            user32.getFunction("ShowWindow").invokeInt(new Object[] {window, SW_SHOWNOACTIVATE});
        }
    }

    void hide() {
        if (!shown) return;
        shown = false;
        user32.getFunction("ShowWindow").invokeInt(new Object[] {window, SW_HIDE});
    }

    void close() {
        user32.getFunction("DestroyWindow").invokeInt(new Object[] {window});
        if (bitmap != null) gdi32.getFunction("DeleteObject").invokeInt(new Object[] {bitmap});
        gdi32.getFunction("DeleteDC").invokeInt(new Object[] {memoryDc});
        user32.getFunction("ReleaseDC").invokeInt(new Object[] {null, screenDc});
    }
}
