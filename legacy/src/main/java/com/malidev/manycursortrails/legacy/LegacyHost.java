package com.malidev.manycursortrails.legacy;

import com.malidev.manycursortrails.core.Batch;
import com.malidev.manycursortrails.core.Core;
import com.malidev.manycursortrails.core.Host;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * The game side of the mod for Minecraft 1.7.10 to 1.12.2. These versions all draw with the same fixed OpenGL calls,
 * so the trail goes straight to OpenGL and the surrounding state is saved and put back around it.
 */
public final class LegacyHost implements Host {
    public static final LegacyHost INSTANCE = new LegacyHost();
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    /** Rows of the widget sheet for each look: a slider is a disabled button with a small button as its handle. */
    private static final int[] ROWS = {46, 66, 86, 46, 66, 86};
    private static final int MAX_IMAGE = 1024;

    private int sheet, custom;
    private boolean sheetTried;

    private LegacyHost() {}

    static ScaledResolution resolution() {
        Minecraft mc = Minecraft.getMinecraft();
        //? if >=1.8 {
        return new ScaledResolution(mc);
        //?} else {
        /*return new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
        *///?}
    }

    /** Called once per frame, right after the open screen has drawn itself. */
    public static void afterScreen(GuiScreen screen, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution scaled = resolution();
        int width = scaled.getScaledWidth(), height = scaled.getScaledHeight();
        double x = Mouse.getX() * (double) width / Math.max(1, mc.displayWidth);
        double y = height - Mouse.getY() * (double) height / Math.max(1, mc.displayHeight);
        int buttons = (Mouse.isButtonDown(0) ? 1 : 0) | (Mouse.isButtonDown(1) ? 2 : 0) | (Mouse.isButtonDown(2) ? 4 : 0);
        int kind = screen instanceof LegacyScreen ? Core.SCREEN_SETTINGS
            : screen instanceof net.minecraft.client.gui.GuiMainMenu ? Core.SCREEN_TITLE
            : screen instanceof net.minecraft.client.gui.inventory.GuiContainer ? Core.SCREEN_CONTAINER
            : screen instanceof net.minecraft.client.gui.GuiChat ? Core.SCREEN_CHAT
            : screen instanceof net.minecraft.client.gui.GuiIngameMenu ? Core.SCREEN_PAUSE : Core.SCREEN_OTHER;
        Core.frame(INSTANCE, width, height, scaled.getScaleFactor(), x, y, mouseX, mouseY, buttons, kind, screen.getClass().getName(), Display.isActive());
    }

    /** Uploads a picture as a texture with sharp pixels and returns its OpenGL name, or 0. */
    private static int upload(InputStream stream) {
        if (stream == null) return 0;
        try (InputStream in = stream) {
            BufferedImage image = ImageIO.read(in);
            if (image == null || image.getWidth() > MAX_IMAGE || image.getHeight() > MAX_IMAGE) return 0;
            int width = image.getWidth(), height = image.getHeight();
            int[] argb = image.getRGB(0, 0, width, height, null, 0, width);
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int color : argb) pixels.put((byte) (color >> 16)).put((byte) (color >> 8)).put((byte) color).put((byte) (color >>> 24));
            pixels.flip();
            GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            GL11.glPopAttrib();
            return texture;
        } catch (IOException | RuntimeException unreadable) {
            return 0;
        }
    }

    @Override public boolean customImage(File png) {
        if (custom != 0) GL11.glDeleteTextures(custom);
        custom = 0;
        if (png == null) return false;
        try {
            custom = upload(new java.io.FileInputStream(png));
        } catch (IOException missing) {
            return false;
        }
        return custom != 0;
    }

    @Override public void draw(Batch plain, Batch sheetQuads, Batch customQuads) {
        if (!sheetTried) {
            sheetTried = true;
            sheet = upload(LegacyHost.class.getResourceAsStream("/assets/manycursortrails/textures/sprites.png"));
        }
        // Everything changed here is put back by the matching pop, so the game's own state bookkeeping stays right.
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        quads(plain, false);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        if (sheet != 0) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sheet);
            quads(sheetQuads, true);
        }
        if (custom != 0) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, custom);
            quads(customQuads, true);
        }
        GL11.glPopAttrib();
    }

    private static void quads(Batch batch, boolean textured) {
        if (batch.quads == 0) return;
        float[] v = batch.xyuv;
        int[] colors = batch.argb;
        GL11.glBegin(GL11.GL_QUADS);
        for (int n = 0, end = batch.quads * 4; n < end; n++) {
            int p = n * 4, c = colors[n];
            GL11.glColor4ub((byte) (c >> 16), (byte) (c >> 8), (byte) c, (byte) (c >>> 24));
            if (textured) GL11.glTexCoord2f(v[p + 2], v[p + 3]);
            GL11.glVertex2f(v[p], v[p + 1]);
        }
        GL11.glEnd();
    }

    @Override public void fill(int x0, int y0, int x1, int y1, int argb) { Gui.drawRect(x0, y0, x1, y1, argb); }

    private static net.minecraft.client.gui.FontRenderer font() {
        //? if >=1.11 {
        return Minecraft.getMinecraft().fontRenderer;
        //?} else {
        /*return Minecraft.getMinecraft().fontRendererObj;
        *///?}
    }

    @Override public void text(String text, int x, int y, int argb, boolean shadow) {
        if (shadow) font().drawStringWithShadow(text, x, y, argb);
        else font().drawString(text, x, y, argb);
        // The font leaves its last color set, which would tint whatever is drawn next.
        GL11.glColor4f(1, 1, 1, 1);
    }

    @Override public int textWidth(String text) { return font().getStringWidth(text); }

    @Override public void button(int x, int y, int width, int height, int look) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(WIDGETS);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        // The sheet holds one 200 pixel wide button per row; narrower ones are its left and right ends put together.
        int left = width / 2, right = width - left, v = ROWS[look];
        GL11.glBegin(GL11.GL_QUADS);
        part(x, y, 0, v, left, height);
        part(x + left, y, 200 - right, v, right, height);
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    private static void part(int x, int y, int u, int v, int width, int height) {
        float s = 1 / 256f;
        GL11.glTexCoord2f(u * s, v * s);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(u * s, (v + height) * s);
        GL11.glVertex2f(x, y + height);
        GL11.glTexCoord2f((u + width) * s, (v + height) * s);
        GL11.glVertex2f(x + width, y + height);
        GL11.glTexCoord2f((u + width) * s, v * s);
        GL11.glVertex2f(x + width, y);
    }

    private ResourceLocation[] icons;

    @Override public void item(int icon, int x, int y) {
        if (icons == null) {
            icons = new ResourceLocation[com.malidev.manycursortrails.core.Icons.COUNT];
            for (int n = 0; n < icons.length; n++) icons[n] = new ResourceLocation("textures/" + com.malidev.manycursortrails.core.Icons.texture(n, 0) + ".png");
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(icons[icon]);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0, 0);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(0, 1);
        GL11.glVertex2f(x, y + 16);
        GL11.glTexCoord2f(1, 1);
        GL11.glVertex2f(x + 16, y + 16);
        GL11.glTexCoord2f(1, 0);
        GL11.glVertex2f(x + 16, y);
        GL11.glEnd();
        GL11.glPopAttrib();
    }

    @Override public void layer(boolean top) {
        if (top) {
            GL11.glPushMatrix();
            GL11.glTranslatef(0, 0, 400);
        } else GL11.glPopMatrix();
    }

    @Override public void clip(int x0, int y0, int x1, int y1) {
        Minecraft mc = Minecraft.getMinecraft();
        int scale = resolution().getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x0 * scale, mc.displayHeight - y1 * scale, (x1 - x0) * scale, (y1 - y0) * scale);
    }

    @Override public void unclip() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

    @Override public void clickSound() {
        net.minecraft.client.audio.SoundHandler sounds = Minecraft.getMinecraft().getSoundHandler();
        //? if >=1.9 {
        sounds.playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //?} else if >=1.8 {
        /*sounds.playSound(net.minecraft.client.audio.PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
        *///?} else {
        /*sounds.playSound(net.minecraft.client.audio.PositionedSoundRecord.createPositionedSoundRecord(new ResourceLocation("gui.button.press"), 1.0F));
        *///?}
    }

    @Override public String clipboard() { return GuiScreen.getClipboardString(); }

    @Override public void clipboard(String text) { GuiScreen.setClipboardString(text); }

    @Override public boolean functionKey(int number) {
        return Keyboard.isKeyDown(number == 6 ? Keyboard.KEY_F6 : number == 7 ? Keyboard.KEY_F7 : number == 8 ? Keyboard.KEY_F8
            : number == 9 ? Keyboard.KEY_F9 : number == 10 ? Keyboard.KEY_F10 : Keyboard.KEY_F12);
    }

    @Override public void openSettings() {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new LegacyScreen(mc.currentScreen));
    }

    @Override public void closeSettings() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof LegacyScreen) ((LegacyScreen) mc.currentScreen).close();
    }

    @Override public File configDir() {
        //? if >=1.12 {
        return new File(Minecraft.getMinecraft().gameDir, "config");
        //?} else {
        /*return new File(Minecraft.getMinecraft().mcDataDir, "config");
        *///?}
    }
}
