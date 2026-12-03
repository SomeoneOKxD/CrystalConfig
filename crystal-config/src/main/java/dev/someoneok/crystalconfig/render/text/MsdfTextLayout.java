package dev.someoneok.crystalconfig.render.text;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

record MsdfTextLayout(float width, float height, @Nullable Run run) {
    record Quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) {}

    record Run(Identifier texture, List<Quad> quads, float minX, float minY, float maxX, float maxY) {}

    private record ResolvedGlyph(MsdfFont font, MsdfFont.Glyph glyph) {}

    static final class Face {
        final MsdfFont font;
        private final ResolvedGlyph[] ascii = new ResolvedGlyph[128];
        private final Int2ObjectOpenHashMap<ResolvedGlyph> unicode = new Int2ObjectOpenHashMap<>();
        private final ResolvedGlyph missing;

        Face(MsdfFont preferred, MsdfFont regular, MsdfFont medium, MsdfFont semibold,
             MsdfFont mediaBrands, MsdfFont fallbackSymbols) {
            this.font = preferred;
            for (MsdfFont source : new MsdfFont[]{preferred, regular, medium, semibold, mediaBrands, fallbackSymbols}) {
                for (MsdfFont.Glyph glyph : source.glyphs()) {
                    int cp = glyph.codepoint();
                    if (cp >= 0 && cp < ascii.length) {
                        if (ascii[cp] == null) ascii[cp] = new ResolvedGlyph(source, glyph);
                    } else if (!unicode.containsKey(cp)) {
                        unicode.put(cp, new ResolvedGlyph(source, glyph));
                    }
                }
            }
            ResolvedGlyph replacement = wrap(preferred, preferred.glyphOrNull(0xFFFD));
            if (replacement == null) replacement = wrap(regular, regular.glyphOrNull(0xFFFD));
            if (replacement == null) replacement = wrap(preferred, preferred.fallbackGlyph());
            if (replacement == null) replacement = wrap(fallbackSymbols, fallbackSymbols.fallbackGlyph());
            missing = replacement;
        }

        private static ResolvedGlyph wrap(MsdfFont font, MsdfFont.Glyph glyph) {
            return glyph == null ? null : new ResolvedGlyph(font, glyph);
        }

        private ResolvedGlyph resolve(int cp) {
            ResolvedGlyph glyph = cp < ascii.length ? ascii[cp] : unicode.get(cp);
            return glyph != null ? glyph : missing;
        }
    }

    static MsdfTextLayout create(Face face, String text) {
        float cursor = 0;
        float baseline = face.font.ascender();
        ResolvedGlyph previous = null;
        RunBuilder run = null;
        for (int i = 0; i < text.length();) {
            int cp = text.codePointAt(i);
            if (cp == '\n') break;
            i += Character.charCount(cp);
            if (isVariationSelector(cp)) continue;
            ResolvedGlyph resolved = face.resolve(cp);
            if (resolved == null) {
                previous = null;
                continue;
            }
            MsdfFont font = resolved.font();
            MsdfFont.Glyph glyph = resolved.glyph();
            if (previous != null && previous.font() == font) {
                cursor += font.kerning(previous.glyph().codepoint(), glyph.codepoint());
            }
            if (glyph.drawable()) {
                if (run == null) run = new RunBuilder(face.font.texture());
                float x0 = cursor + glyph.xOffset();
                float y0 = baseline + glyph.yOffset();
                run.add(new Quad(x0, y0, x0 + glyph.width(), y0 + glyph.height(),
                        glyph.u0(), glyph.v0(), glyph.u1(), glyph.v1()));
            }
            cursor += glyph.advance();
            previous = resolved;
        }
        return new MsdfTextLayout(cursor, face.font.lineHeight(), run == null ? null : run.finish());
    }

    private static boolean isVariationSelector(int codepoint) {
        return (codepoint >= 0xFE00 && codepoint <= 0xFE0F)
                || (codepoint >= 0xE0100 && codepoint <= 0xE01EF);
    }

    private static final class RunBuilder {
        private final Identifier texture;
        private final List<Quad> quads = new ArrayList<>();
        private float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        private float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;

        private RunBuilder(Identifier texture) { this.texture = texture; }

        private void add(Quad q) {
            quads.add(q);
            minX = Math.min(minX, q.x0());
            minY = Math.min(minY, q.y0());
            maxX = Math.max(maxX, q.x1());
            maxY = Math.max(maxY, q.y1());
        }

        private Run finish() {
            return new Run(texture, List.copyOf(quads), minX, minY, maxX, maxY);
        }
    }
}
