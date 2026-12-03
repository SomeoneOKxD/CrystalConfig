package dev.someoneok.crystalconfig.render.text;

import dev.someoneok.crystalconfig.render.ColorRGBA;
import dev.someoneok.crystalconfig.render.TextMetrics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class MsdfTextRenderer {
    private static final int LAYOUT_CACHE_LIMIT = 512;
    private static final int MAX_CACHED_TEXT_LENGTH = 256;
    private static final int LAYOUT_CACHE_CHAR_BUDGET = 32768;
    private static final AtomicLong RESOURCE_EPOCH = new AtomicLong();
    private static final MsdfTextRenderer INSTANCE = new MsdfTextRenderer();

    private FontState state;

    private MsdfTextRenderer() {}

    public static MsdfTextRenderer get() { return INSTANCE; }

    public static void invalidateResources() { RESOURCE_EPOCH.incrementAndGet(); }

    public static long resourceEpoch() { return RESOURCE_EPOCH.get(); }

    private FontState state() {
        long epoch = RESOURCE_EPOCH.get();
        if (state == null || state.epoch != epoch) {
            FontState loaded = new FontState(epoch);
            MsdfTextRunRenderState.clearTextureSetups();
            state = loaded;
        }
        return state;
    }

    public TextMetrics measureText(String text, float fontSize, String fontFace) {
        FontState fonts = state();
        MsdfTextLayout layout = fonts.layout(text == null ? "" : text, fonts.select(fontFace));
        return new TextMetrics(layout.width() * fontSize, layout.height() * fontSize);
    }

    public void drawText(GuiGraphicsExtractor graphics, String text, float x, float y, float fontSize, String fontFace, ColorRGBA color, float opacity, boolean shadow) {
        if (text == null || text.isEmpty() || opacity <= 0.0f || color.a() == 0
                || !Float.isFinite(fontSize) || fontSize <= 0.0f) return;

        FontState fonts = state();
        MsdfTextLayout layout = fonts.layout(text, fonts.select(fontFace));
        MsdfTextLayout.Run run = layout.run();
        if (run == null) return;

        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        int argb = color.multiplyAlpha(opacity).toArgb();
        if (shadow) {
            int a = (argb >>> 24) & 0xFF;
            int r = Math.round(((argb >>> 16) & 0xFF) * 0.25f);
            int g = Math.round(((argb >>> 8) & 0xFF) * 0.25f);
            int b = Math.round((argb & 0xFF) * 0.25f);
            int shadowColor = (a << 24) | (r << 16) | (g << 8) | b;
            submit(graphics, run, pose, scissor, x + 1.0f, y + 1.0f, fontSize, shadowColor);
        }
        submit(graphics, run, pose, scissor, x, y, fontSize, argb);
    }

    private static void submit(GuiGraphicsExtractor graphics, MsdfTextLayout.Run run, Matrix3x2f pose,
                               ScreenRectangle scissor, float x, float y, float size, int color) {
        graphics.guiRenderState.addGuiElement(new MsdfTextRunRenderState(pose, run, x, y, size, color, scissor));
    }

    private record LayoutKey(String text, MsdfTextLayout.Face face) {}

    private static final class FontState {
        final long epoch;
        final MsdfTextLayout.Face regular, medium, semibold, mediaBrands;
        final LinkedHashMap<LayoutKey, MsdfTextLayout> layouts = new LinkedHashMap<>(128, 0.75f, true);
        int cachedCharacters;

        FontState(long epoch) {
            this.epoch = epoch;
            Map<String, MsdfFont> fonts = MsdfFont.loadFaces();
            MsdfFont r = fonts.get("regular"), m = fonts.get("medium"), s = fonts.get("semibold");
            MsdfFont b = fonts.get("media-brands"), f = fonts.get("fallback-symbols");
            regular = new MsdfTextLayout.Face(r, r, m, s, b, f);
            medium = new MsdfTextLayout.Face(m, r, m, s, b, f);
            semibold = new MsdfTextLayout.Face(s, r, m, s, b, f);
            mediaBrands = new MsdfTextLayout.Face(b, r, m, s, b, f);
        }

        MsdfTextLayout layout(String text, MsdfTextLayout.Face face) {
            if (text.length() > MAX_CACHED_TEXT_LENGTH) return MsdfTextLayout.create(face, text);
            LayoutKey key = new LayoutKey(text, face);
            MsdfTextLayout cached = layouts.get(key);
            if (cached != null) return cached;
            MsdfTextLayout layout = MsdfTextLayout.create(face, text);
            layouts.put(key, layout);
            cachedCharacters += text.length();
            while (layouts.size() > LAYOUT_CACHE_LIMIT || cachedCharacters > LAYOUT_CACHE_CHAR_BUDGET) {
                var iterator = layouts.keySet().iterator();
                cachedCharacters -= iterator.next().text().length();
                iterator.remove();
            }
            return layout;
        }

        MsdfTextLayout.Face select(String face) {
            if (face == null) return regular;
            String f = face.toLowerCase(Locale.ROOT);
            if (f.contains("media") || f.contains("brand") || f.contains("social") || f.contains("icon")) return mediaBrands;
            if (f.contains("semibold") || f.contains("semi_bold") || f.contains("bold") || f.contains("title")) return semibold;
            if (f.contains("medium") || f.contains("selected")) return medium;
            return regular;
        }
    }
}
