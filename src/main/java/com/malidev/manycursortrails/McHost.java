package com.malidev.manycursortrails;

import com.malidev.manycursortrails.core.Batch;
import com.malidev.manycursortrails.core.Core;
import com.malidev.manycursortrails.core.Host;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The game side of the mod. The engine in the core package never touches Minecraft; everything it needs goes through
 * this class, which uses only what the game offers on every graphics backend: no OpenGL calls of its own from 1.17 on,
 * no window library calls, no mixins.
 */
public final class McHost implements Host {
    public static final McHost INSTANCE = new McHost();
    private static final ResourceLocation SHEET = id(Core.MOD_ID, "sprites"), CUSTOM = id(Core.MOD_ID, "custom");
    /** The largest custom image accepted, so a wrong file cannot fill the graphics memory. */
    private static final int MAX_IMAGE = 1024;

    //? if >=1.20 {
    net.minecraft.client.gui.GuiGraphics graphics;
    //?} else if >=1.16 {
    /*com.mojang.blaze3d.vertex.PoseStack graphics;
    *///?}
    private DynamicTexture sheet, custom;
    private boolean sheetTried;

    private McHost() {}

    static ResourceLocation id(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }

    static Window window() {
        //? if >=1.15 {
        return Minecraft.getInstance().getWindow();
        //?} else {
        /*return Minecraft.getInstance().window;
        *///?}
    }

    static Screen currentScreen() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.screen();
        *///?} else {
        return Minecraft.getInstance().screen;
        //?}
    }

    static void show(Screen screen) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    /** Every loader calls this once per frame, right after the open screen has drawn itself. */
    //? if >=1.20 {
    public static void afterScreen(Screen screen, net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY) {
        INSTANCE.graphics = graphics;
        INSTANCE.frame(screen, mouseX, mouseY);
    }
    //?} else if >=1.16 {
    /*public static void afterScreen(Screen screen, com.mojang.blaze3d.vertex.PoseStack graphics, int mouseX, int mouseY) {
        INSTANCE.graphics = graphics;
        INSTANCE.frame(screen, mouseX, mouseY);
    }
    *///?} else {
    /*public static void afterScreen(Screen screen, int mouseX, int mouseY) {
        INSTANCE.frame(screen, mouseX, mouseY);
    }
    *///?}

    private void frame(Screen screen, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Window window = window();
        int width = window.getGuiScaledWidth(), height = window.getGuiScaledHeight();
        //? if >=26.4 {
        /*double x = mc.mouseHandler.getScaledXPos(window), y = mc.mouseHandler.getScaledYPos(window);
        // Minecraft 26.4 runs its window on SDL and no longer remembers which buttons are down.
        int mask = org.lwjgl.sdl.SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer) null, null);
        int buttons = ((mask & org.lwjgl.sdl.SDLMouse.SDL_BUTTON_LMASK) != 0 ? 1 : 0) | ((mask & org.lwjgl.sdl.SDLMouse.SDL_BUTTON_RMASK) != 0 ? 2 : 0)
            | ((mask & org.lwjgl.sdl.SDLMouse.SDL_BUTTON_MMASK) != 0 ? 4 : 0);
        *///?} else {
        // The mouse handler counts in window coordinates, which are not pixels on a high-density display.
        double x = mc.mouseHandler.xpos() * width / Math.max(1, window.getScreenWidth());
        double y = mc.mouseHandler.ypos() * height / Math.max(1, window.getScreenHeight());
        int buttons = (mc.mouseHandler.isLeftPressed() ? 1 : 0) | (mc.mouseHandler.isRightPressed() ? 2 : 0);
        //? if >=1.17
        if (mc.mouseHandler.isMiddlePressed()) buttons |= 4;
        //?}
        int kind = screen instanceof SettingsScreen ? Core.SCREEN_SETTINGS
            : screen instanceof net.minecraft.client.gui.screens.TitleScreen ? Core.SCREEN_TITLE
            : screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen ? Core.SCREEN_CONTAINER
            : screen instanceof net.minecraft.client.gui.screens.ChatScreen ? Core.SCREEN_CHAT
            : screen instanceof net.minecraft.client.gui.screens.PauseScreen ? Core.SCREEN_PAUSE : Core.SCREEN_OTHER;
        Core.frame(this, width, height, window.getGuiScale(), x, y, mouseX, mouseY, buttons, kind, screen.getClass().getName(), mc.isWindowActive());
    }

    private DynamicTexture load(ResourceLocation name, InputStream stream) {
        if (stream == null) return null;
        try (InputStream in = stream) {
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() > MAX_IMAGE || image.getHeight() > MAX_IMAGE) {
                image.close();
                return null;
            }
            //? if >=26.4 {
            /*// Minecraft 26.4 copies the picture into a texture and hands that to the texture manager through a provider.
            // DynamicTexture reads TextureResources here: the build script renames it for 26.4.
            DynamicTexture texture = DynamicTexture.from2dImage(name::toString, image);
            image.close();
            Minecraft.getInstance().getTextureManager().registerProvider(name, new net.minecraft.client.renderer.texture.ExternalTextureProvider(texture));
            *///?} else if >=1.21.5 {
            /*DynamicTexture texture = new DynamicTexture(name::toString, image);
            Minecraft.getInstance().getTextureManager().register(name, texture);
            *///?} else {
            DynamicTexture texture = new DynamicTexture(image);
            Minecraft.getInstance().getTextureManager().register(name, texture);
            //?}
            return texture;
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    @Override public boolean customImage(File png) {
        Minecraft.getInstance().getTextureManager().release(CUSTOM);
        //? if >=26.4
        //if (custom != null) custom.close();
        custom = null;
        if (png == null) return false;
        try {
            custom = load(CUSTOM, new FileInputStream(png));
        } catch (IOException missing) {
            return false;
        }
        return custom != null;
    }

    @Override public void draw(Batch plain, Batch sheetQuads, Batch customQuads) {
        if (!sheetTried) {
            sheetTried = true;
            sheet = load(SHEET, McHost.class.getResourceAsStream("/assets/manycursortrails/textures/sprites.png"));
        }
        //? if >=1.21.6 {
        /*submit(plain, null);
        if (sheet != null) submit(sheetQuads, sheet);
        if (custom != null) submit(customQuads, custom);
        *///?} else if >=1.21.2 {
        graphics.drawSpecial(source -> {
            emit(source.getBuffer(net.minecraft.client.renderer.RenderType.guiOverlay()), plain, false, 0);
            if (sheet != null) emit(source.getBuffer(net.minecraft.client.renderer.RenderType.guiTexturedOverlay(SHEET)), sheetQuads, true, 0);
            if (custom != null) emit(source.getBuffer(net.minecraft.client.renderer.RenderType.guiTexturedOverlay(CUSTOM)), customQuads, true, 0);
        });
        //?} else {
        /*//? if >=1.20
        graphics.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(770, 771, 1, 0);
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        //? if <1.17 {
        /^com.mojang.blaze3d.systems.RenderSystem.disableAlphaTest();
        com.mojang.blaze3d.systems.RenderSystem.shadeModel(7425);
        com.mojang.blaze3d.systems.RenderSystem.disableTexture();
        ^///?}
        direct(plain, null);
        //? if <1.17
        //com.mojang.blaze3d.systems.RenderSystem.enableTexture();
        if (sheet != null) direct(sheetQuads, SHEET);
        if (custom != null) direct(customQuads, CUSTOM);
        //? if <1.17 {
        /^com.mojang.blaze3d.systems.RenderSystem.shadeModel(7424);
        com.mojang.blaze3d.systems.RenderSystem.enableAlphaTest();
        ^///?}
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        *///?}
    }

    //? if >=1.21.6 {
    /*private static final org.joml.Matrix3x2f IDENTITY = new org.joml.Matrix3x2f();
    private static java.lang.reflect.Field stateField;
    /^* The rectangle the settings screen is clipping to right now, or null. ^/
    private net.minecraft.client.gui.navigation.ScreenRectangle clip;

    /^* From 1.21.6 a screen no longer draws; it hands over a list of things to draw. The trail joins that list as one entry per texture. ^/
    private void submit(Batch batch, DynamicTexture texture) {
        if (batch.quads == 0) return;
        try {
            // The list is private and has another name on every loader, so it is found by its type.
            if (stateField == null) for (java.lang.reflect.Field field : graphics.getClass().getDeclaredFields())
                if (field.getType() == net.minecraft.client.gui.render.state.GuiRenderState.class) {
                    field.setAccessible(true);
                    stateField = field;
                }
            if (stateField == null) return;
            Window window = window();
            ((net.minecraft.client.gui.render.state.GuiRenderState) stateField.get(graphics)).submitGuiElement(new Quads(batch, texture,
                new net.minecraft.client.gui.navigation.ScreenRectangle(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight()), clip));
        } catch (ReflectiveOperationException | RuntimeException closed) {
            // Without access to the list nothing is drawn; the game itself is not affected.
        }
    }

    private static final class Quads implements net.minecraft.client.gui.render.state.GuiElementRenderState {
        private final Batch batch;
        private final DynamicTexture texture;
        private final net.minecraft.client.gui.navigation.ScreenRectangle bounds, scissor;

        Quads(Batch batch, DynamicTexture texture, net.minecraft.client.gui.navigation.ScreenRectangle bounds, net.minecraft.client.gui.navigation.ScreenRectangle scissor) {
            this.batch = batch;
            this.texture = texture;
            this.bounds = bounds;
            this.scissor = scissor;
        }

        //? if >=1.21.9 {
        /^@Override public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer out) { emit(out, batch, texture != null, 0); }
        ^///?} else {
        @Override public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer out, float z) { emit(out, batch, texture != null, z); }
        //?}

        //? if >=26.4 {
        /^@Override public net.minecraft.client.gui.GuiPipeline pipeline() {
            return texture != null ? net.minecraft.client.gui.GuiPipeline.TEXTURED : net.minecraft.client.gui.GuiPipeline.DEFAULT;
        }
        ^///?} else {
        @Override public com.mojang.blaze3d.pipeline.RenderPipeline pipeline() {
            return texture != null ? net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED : net.minecraft.client.renderer.RenderPipelines.GUI;
        }
        //?}

        @Override public net.minecraft.client.gui.render.TextureSetup textureSetup() {
            if (texture == null) return net.minecraft.client.gui.render.TextureSetup.noTexture();
            //? if >=26.4 {
            /^return net.minecraft.client.gui.render.TextureSetup.singleTexture(texture.textureView(), texture.sampler());
            ^///?} else if >=1.21.11 {
            /^return net.minecraft.client.gui.render.TextureSetup.singleTexture(texture.getTextureView(), texture.getSampler());
            ^///?} else {
            return net.minecraft.client.gui.render.TextureSetup.singleTexture(texture.getTextureView());
            //?}
        }

        @Override public net.minecraft.client.gui.navigation.ScreenRectangle scissorArea() { return scissor; }

        @Override public net.minecraft.client.gui.navigation.ScreenRectangle bounds() { return bounds; }
    }
    *///?}

    //? if >=1.21 {
    private static void emit(com.mojang.blaze3d.vertex.VertexConsumer out, Batch batch, boolean textured, float z) {
        float[] v = batch.xyuv;
        int[] colors = batch.argb;
        for (int n = 0, end = batch.quads * 4; n < end; n++) {
            int p = n * 4;
            //? if >=1.21.9 {
            /*com.mojang.blaze3d.vertex.VertexConsumer vertex = out.addVertexWith2DPose(IDENTITY, v[p], v[p + 1]);
            *///?} else if >=1.21.6 {
            /*com.mojang.blaze3d.vertex.VertexConsumer vertex = out.addVertexWith2DPose(IDENTITY, v[p], v[p + 1], z);
            *///?} else {
            com.mojang.blaze3d.vertex.VertexConsumer vertex = out.addVertex(v[p], v[p + 1], z);
            //?}
            if (textured) vertex.setUv(v[p + 2], v[p + 3]);
            vertex.setColor(colors[n]);
        }
    }
    //?}

    //? if <1.21.2 {
    /*/^* Before 1.21.2 the trail is drawn at once, the way the game's own screens fill a rectangle. ^/
    private static void direct(Batch batch, ResourceLocation texture) {
        if (batch.quads == 0) return;
        com.mojang.blaze3d.vertex.VertexFormat format = texture == null ? com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR
            : com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX_COLOR;
        //? if >=1.17 {
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
        if (texture == null) com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        else {
            com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader);
            com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, texture);
        }
        //?} else {
        /^com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, 1);
        if (texture != null) Minecraft.getInstance().getTextureManager().bind(texture);
        ^///?}
        //? if >=1.21 {
        com.mojang.blaze3d.vertex.BufferBuilder out = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, format);
        emit(out, batch, texture != null, 0);
        com.mojang.blaze3d.vertex.MeshData mesh = out.build();
        if (mesh != null) com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(mesh);
        //?} else if >=1.17 {
        /^com.mojang.blaze3d.vertex.BufferBuilder out = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        out.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, format);
        vertices(out, batch, texture != null);
        ^///?} else {
        /^com.mojang.blaze3d.vertex.BufferBuilder out = com.mojang.blaze3d.vertex.Tesselator.getInstance().getBuilder();
        out.begin(7, format);
        vertices(out, batch, texture != null);
        ^///?}
    }
    *///?}

    //? if <1.21 {
    /*private static void vertices(com.mojang.blaze3d.vertex.BufferBuilder out, Batch batch, boolean textured) {
        float[] v = batch.xyuv;
        int[] colors = batch.argb;
        for (int n = 0, end = batch.quads * 4; n < end; n++) {
            int p = n * 4, c = colors[n];
            out.vertex(v[p], v[p + 1], 0.0);
            if (textured) out.uv(v[p + 2], v[p + 3]);
            out.color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
        }
        com.mojang.blaze3d.vertex.Tesselator.getInstance().end();
    }
    *///?}

    @Override public void fill(int x0, int y0, int x1, int y1, int argb) {
        //? if >=1.20 {
        graphics.fill(x0, y0, x1, y1, argb);
        //?} else if >=1.16 {
        /*net.minecraft.client.gui.GuiComponent.fill(graphics, x0, y0, x1, y1, argb);
        *///?} else {
        /*net.minecraft.client.gui.GuiComponent.fill(x0, y0, x1, y1, argb);
        *///?}
    }

    @Override public void text(String text, int x, int y, int argb, boolean shadow) {
        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        //? if >=26.1 {
        /*graphics.text(font, text, x, y, argb, shadow);
        *///?} else if >=1.20 {
        graphics.drawString(font, text, x, y, argb, shadow);
        //?} else if >=1.16 {
        /*if (shadow) font.drawShadow(graphics, text, x, y, argb);
        else font.draw(graphics, text, x, y, argb);
        *///?} else {
        /*if (shadow) font.drawShadow(text, x, y, argb);
        else font.draw(text, x, y, argb);
        *///?}
    }

    @Override public int textWidth(String text) { return Minecraft.getInstance().font.width(text); }

    //? if >=1.20.2 {
    private static final ResourceLocation[] LOOKS = {id("minecraft", "widget/button_disabled"), id("minecraft", "widget/button"),
        id("minecraft", "widget/button_highlighted"), id("minecraft", "widget/slider"), id("minecraft", "widget/slider_handle"),
        id("minecraft", "widget/slider_handle_highlighted")};
    //?} else {
    /*private static final ResourceLocation WIDGETS = id("minecraft", "textures/gui/widgets.png");
    /^* Rows of the widget sheet for each look: a slider is a disabled button with a small button as its handle. ^/
    private static final int[] ROWS = {46, 66, 86, 46, 66, 86};
    *///?}

    @Override public void button(int x, int y, int width, int height, int look) {
        //? if >=26.4 {
        /*graphics.blitSprite(net.minecraft.client.gui.GuiPipeline.TEXTURED, LOOKS[look], x, y, width, height);
        *///?} else if >=1.21.6 {
        /*graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, LOOKS[look], x, y, width, height);
        *///?} else if >=1.21.2 {
        graphics.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured, LOOKS[look], x, y, width, height);
        //?} else if >=1.20.2 {
        /*graphics.blitSprite(LOOKS[look], x, y, width, height);
        *///?} else {
        /*// The sheet holds one 200 pixel wide button per row; narrower ones are its left and right ends put together.
        int left = width / 2, right = width - left, v = ROWS[look];
        blit(x, y, 0, v, left, height);
        blit(x + left, y, 200 - right, v, right, height);
        *///?}
    }

    //? if <1.20.2 {
    /*private void blit(int x, int y, int u, int v, int width, int height) {
        //? if >=1.20 {
        graphics.blit(WIDGETS, x, y, u, v, width, height);
        //?} else if >=1.17 {
        /^com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, WIDGETS);
        net.minecraft.client.gui.GuiComponent.blit(graphics, x, y, u, v, width, height, 256, 256);
        ^///?} else if >=1.16 {
        /^com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(WIDGETS);
        net.minecraft.client.gui.GuiComponent.blit(graphics, x, y, u, v, width, height, 256, 256);
        ^///?} else {
        /^com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(WIDGETS);
        net.minecraft.client.gui.GuiComponent.blit(x, y, u, v, width, height, 256, 256);
        ^///?}
    }
    *///?}

    private ResourceLocation[] icons;

    @Override public void item(int icon, int x, int y) {
        if (icons == null) {
            //? if >=1.17 {
            int era = 2;
            //?} else {
            /*int era = 1;
            *///?}
            icons = new ResourceLocation[com.malidev.manycursortrails.core.Icons.COUNT];
            for (int n = 0; n < icons.length; n++) icons[n] = id("minecraft", "textures/" + com.malidev.manycursortrails.core.Icons.texture(n, era) + ".png");
        }
        ResourceLocation texture = icons[icon];
        //? if >=26.4 {
        /*graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else if >=1.21.6 {
        /*graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else if >=1.21.2 {
        graphics.blit(net.minecraft.client.renderer.RenderType::guiTextured, texture, x, y, 0, 0, 16, 16, 16, 16);
        //?} else if >=1.20 {
        /*graphics.blit(texture, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else if >=1.17 {
        /*com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, texture);
        net.minecraft.client.gui.GuiComponent.blit(graphics, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else if >=1.16 {
        /*com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(texture);
        net.minecraft.client.gui.GuiComponent.blit(graphics, x, y, 0, 0, 16, 16, 16, 16);
        *///?} else {
        /*com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(texture);
        net.minecraft.client.gui.GuiComponent.blit(x, y, 0, 0, 16, 16, 16, 16);
        *///?}
    }

    @Override public void layer(boolean top) {
        //? if >=1.21.6 {
        /*if (top) graphics.nextStratum();
        *///?} else if >=1.20 {
        if (top) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 400);
        } else graphics.pose().popPose();
        //?} else if >=1.16 {
        /*if (top) {
            graphics.pushPose();
            graphics.translate(0, 0, 400);
        } else graphics.popPose();
        *///?} else {
        /*if (top) {
            com.mojang.blaze3d.systems.RenderSystem.pushMatrix();
            com.mojang.blaze3d.systems.RenderSystem.translatef(0, 0, 400);
        } else com.mojang.blaze3d.systems.RenderSystem.popMatrix();
        *///?}
    }

    @Override public void clip(int x0, int y0, int x1, int y1) {
        //? if >=1.21.6
        //clip = new net.minecraft.client.gui.navigation.ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
        //? if >=1.20 {
        graphics.enableScissor(x0, y0, x1, y1);
        //?} else if >=1.16 {
        /*Window window = window();
        double scale = window.getGuiScale();
        com.mojang.blaze3d.systems.RenderSystem.enableScissor((int) (x0 * scale), (int) (window.getHeight() - y1 * scale), (int) ((x1 - x0) * scale), (int) ((y1 - y0) * scale));
        *///?} else {
        /*Window window = window();
        double scale = window.getGuiScale();
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor((int) (x0 * scale), (int) (window.getHeight() - y1 * scale), (int) ((x1 - x0) * scale), (int) ((y1 - y0) * scale));
        *///?}
    }

    @Override public void unclip() {
        //? if >=1.21.6
        //clip = null;
        //? if >=1.20 {
        graphics.disableScissor();
        //?} else if >=1.16 {
        /*com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        *///?} else {
        /*org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        *///?}
    }

    @Override public void clickSound() {
        //? if >=26.4 {
        /*Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
        *///?} else {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        //?}
    }

    @Override public String clipboard() { return Minecraft.getInstance().keyboardHandler.getClipboard(); }

    @Override public void clipboard(String text) { Minecraft.getInstance().keyboardHandler.setClipboard(text); }

    @Override public boolean functionKey(int number) {
        //? if >=1.17 {
        int key = number == 6 ? InputConstants.KEY_F6 : number == 7 ? InputConstants.KEY_F7 : number == 8 ? InputConstants.KEY_F8
            : number == 9 ? InputConstants.KEY_F9 : number == 10 ? InputConstants.KEY_F10 : InputConstants.KEY_F12;
        //?} else {
        /*int key = 289 + number;
        *///?}
        //? if >=26.3 {
        /*return InputConstants.isKeyDown(key);
        *///?} else if >=1.21.9 {
        /*return InputConstants.isKeyDown(window(), key);
        *///?} else {
        return InputConstants.isKeyDown(window().getWindow(), key);
        //?}
    }

    @Override public void openSettings() { show(new SettingsScreen(currentScreen())); }

    @Override public void closeSettings() {
        Screen screen = currentScreen();
        if (screen instanceof SettingsScreen) screen.onClose();
    }

    @Override public File configDir() { return new File(Minecraft.getInstance().gameDirectory, "config"); }
}
