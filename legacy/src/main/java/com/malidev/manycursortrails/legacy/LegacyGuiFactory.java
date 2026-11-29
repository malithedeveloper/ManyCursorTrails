package com.malidev.manycursortrails.legacy;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.client.IModGuiFactory;

/** Puts the settings screen behind the Config button of Forge's mod list. */
public final class LegacyGuiFactory implements IModGuiFactory {
    @Override public void initialize(Minecraft minecraft) {}

    //? if >=1.11 {
    @Override public boolean hasConfigGui() { return true; }

    @Override public GuiScreen createConfigGui(GuiScreen parent) { return new LegacyScreen(parent); }
    //?}

    // Forge asked for the screen's class before 1.12, and 1.11 wants both forms.
    //? if <1.12 {
    /*@Override public Class<? extends GuiScreen> mainConfigGuiClass() { return LegacyScreen.class; }

    @Override public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) { return null; }
    *///?}

    @Override public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() { return null; }
}
