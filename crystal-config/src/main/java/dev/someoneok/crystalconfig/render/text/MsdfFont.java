package dev.someoneok.crystalconfig.render.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.DataInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class MsdfFont {
    public record Glyph(
            int codepoint,
            float advance,
            float planeLeft,
            float planeBottom,
            float planeRight,
            float planeTop,
            float atlasLeft,
            float atlasBottom,
            float atlasRight,
            float atlasTop,
            float xOffset,
            float yOffset,
            float width,
            float height,
            float u0,
            float v0,
            float u1,
            float v1,
            boolean drawable
    ) {}

    private final Identifier texture;
    private final Map<Integer, Glyph> glyphs;
    private final Glyph fallbackGlyph;
    private final Long2FloatOpenHashMap kerning;
    private final float atlasWidth;
    private final float atlasHeight;
    private final float atlasSize;
    private final float lineHeight;
    private final float ascender;
    private final float descender;

    private MsdfFont(
            Identifier texture,
            Map<Integer, Glyph> glyphs,
            Long2FloatOpenHashMap kerning,
            float atlasWidth,
            float atlasHeight,
            float atlasSize,
            float lineHeight,
            float ascender,
            float descender
    ) {
        this.texture = texture;
        this.glyphs = Map.copyOf(glyphs);
        this.kerning = kerning;
        this.fallbackGlyph = chooseFallback(glyphs);
        this.atlasWidth = atlasWidth;
        this.atlasHeight = atlasHeight;
        this.atlasSize = atlasSize;
        this.lineHeight = lineHeight;
        this.ascender = ascender;
        this.descender = descender;
    }

    public static Optional<MsdfFont> tryLoad(String name) {
        try {
            return Optional.of(load(name));
        } catch (RuntimeException ignored) {
            return Optional.empty();
        }
    }

    private static final Set<String> FACE_NAMES = Set.of("regular", "medium", "semibold", "fallback-symbols", "media-brands");
    private static final Identifier SHARED_METADATA = Identifier.fromNamespaceAndPath("crystalconfig", "msdf/shared.json");
    private static final Identifier SHARED_TEXTURE = Identifier.fromNamespaceAndPath("crystalconfig", "textures/msdf/shared.png");

    static Map<String, MsdfFont> loadFaces() {
        try {
            var manager = Minecraft.getInstance().getResourceManager();
            var metadata = manager.getResourceOrThrow(SHARED_METADATA);
            var image = manager.getResourceOrThrow(SHARED_TEXTURE);
            if (!metadata.sourcePackId().equals(image.sourcePackId())) {
                throw new IllegalArgumentException("Shared MSDF PNG and JSON must come from the same resource pack");
            }
            JsonObject root;
            try (var reader = new InputStreamReader(metadata.open(), StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(reader).getAsJsonObject();
            }
            JsonObject atlas = root.getAsJsonObject("atlas");
            validateAtlas(atlas);
            try (var stream = new DataInputStream(image.open())) {
                if (stream.readLong() != 0x89504E470D0A1A0AL || stream.readInt() != 13
                        || stream.readInt() != 0x49484452
                        || stream.readInt() != atlas.get("width").getAsInt()
                        || stream.readInt() != atlas.get("height").getAsInt()) {
                    throw new IllegalArgumentException("Shared MSDF PNG dimensions do not match JSON");
                }
            }
            Map<String, MsdfFont> fonts = new HashMap<>();
            for (JsonElement element : root.getAsJsonArray("variants")) {
                JsonObject face = element.getAsJsonObject();
                String name = face.get("name").getAsString();
                if (!FACE_NAMES.contains(name) || fonts.containsKey(name)) {
                    throw new IllegalArgumentException("Unexpected or duplicate shared MSDF face: " + name);
                }
                fonts.put(name, parse(SHARED_TEXTURE, atlas, face));
            }
            if (!fonts.keySet().equals(FACE_NAMES)) {
                throw new IllegalArgumentException("Shared MSDF atlas must contain all five faces: " + FACE_NAMES);
            }
            return Map.copyOf(fonts);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load CrystalConfig's shared MSDF atlas. "
                    + "Check that shared.png and shared.json are present and matching, including any resource pack overrides.", e);
        }
    }

    public static MsdfFont load(String name) {
        if (!FACE_NAMES.contains(name)) throw new IllegalArgumentException("Unknown MSDF font face: " + name);
        return loadFaces().get(name);
    }

    private static void validateAtlas(JsonObject atlas) {
        if (!"msdf".equals(atlas.get("type").getAsString())
                || !"bottom".equals(atlas.get("yOrigin").getAsString())
                || getFloat(atlas, "distanceRange", 0) != 2.0f
                || getFloat(atlas, "distanceRangeMiddle", 0) != 0.0f
                || !(getFloat(atlas, "width", 0) > 0) || !(getFloat(atlas, "height", 0) > 0)) {
            throw new IllegalArgumentException("Incompatible MSDF atlas (expected bottom origin, symmetric 2px range)");
        }
    }

    private static MsdfFont parse(Identifier textureId, JsonObject atlas, JsonObject root) {
        JsonObject metrics = root.getAsJsonObject("metrics");
        float atlasWidth = getFloat(atlas, "width", 1.0f);
        float atlasHeight = getFloat(atlas, "height", 1.0f);
        float atlasSize = getFloat(atlas, "size", 48.0f);
        float lineHeight = getFloat(metrics, "lineHeight", 1.0f);
        float ascender = getFloat(metrics, "ascender", 0.8f);
        float descender = getFloat(metrics, "descender", -0.2f);
        if (!Float.isFinite(ascender) || !Float.isFinite(descender)
                || !Float.isFinite(lineHeight) || lineHeight <= 0.0f
                || !Float.isFinite(atlasSize) || atlasSize <= 0.0f) {
            throw new IllegalArgumentException("Invalid MSDF metrics");
        }

        Map<Integer, Glyph> glyphs = new HashMap<>(256);
        JsonArray array = root.getAsJsonArray("glyphs");
        for (JsonElement element : array) {
            JsonObject g = element.getAsJsonObject();
            int unicode = g.get("unicode").getAsInt();
            float advance = getFloat(g, "advance", 0.0f);

            if (!Character.isValidCodePoint(unicode) || (unicode >= 0xD800 && unicode <= 0xDFFF)
                    || !Float.isFinite(advance) || glyphs.containsKey(unicode)
                    || g.has("planeBounds") != g.has("atlasBounds")) {
                throw new IllegalArgumentException("Invalid or duplicate MSDF glyph: " + unicode);
            }
            if (!g.has("planeBounds")) {
                glyphs.put(unicode, new Glyph(unicode, advance, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false));
                continue;
            }

            JsonObject plane = g.getAsJsonObject("planeBounds");
            JsonObject atlasBounds = g.getAsJsonObject("atlasBounds");
            float planeLeft = getFloat(plane, "left", 0.0f);
            float planeBottom = getFloat(plane, "bottom", 0.0f);
            float planeRight = getFloat(plane, "right", 0.0f);
            float planeTop = getFloat(plane, "top", 0.0f);
            float atlasLeft = getFloat(atlasBounds, "left", 0.0f);
            float atlasBottom = getFloat(atlasBounds, "bottom", 0.0f);
            float atlasRight = getFloat(atlasBounds, "right", 0.0f);
            float atlasTop = getFloat(atlasBounds, "top", 0.0f);
            if (!(atlasLeft >= 0 && atlasLeft < atlasRight && atlasRight <= atlasWidth
                    && atlasBottom >= 0 && atlasBottom < atlasTop && atlasTop <= atlasHeight
                    && Float.isFinite(planeLeft) && Float.isFinite(planeRight)
                    && Float.isFinite(planeBottom) && Float.isFinite(planeTop)
                    && planeLeft < planeRight && planeBottom < planeTop)) {
                throw new IllegalArgumentException("Invalid MSDF glyph bounds: " + unicode);
            }
            boolean drawable = true;

            glyphs.put(unicode, new Glyph(
                    unicode,
                    advance,
                    planeLeft,
                    planeBottom,
                    planeRight,
                    planeTop,
                    atlasLeft,
                    atlasBottom,
                    atlasRight,
                    atlasTop,
                    planeLeft,
                    -planeTop,
                    planeRight - planeLeft,
                    planeTop - planeBottom,
                    atlasLeft / atlasWidth,
                    1.0f - atlasTop / atlasHeight,
                    atlasRight / atlasWidth,
                    1.0f - atlasBottom / atlasHeight,
                    drawable
            ));
        }

        Long2FloatOpenHashMap kerning = new Long2FloatOpenHashMap();
        JsonArray groups = root.getAsJsonArray("kerningGroups");
        JsonArray pairs = root.getAsJsonArray("kerning");
        if (groups != null) {
            if (pairs != null) throw new IllegalArgumentException("Ambiguous MSDF kerning encoding");
            for (JsonElement element : groups) {
                JsonArray group = element.getAsJsonArray();
                if (group.size() != 3) throw new IllegalArgumentException("Invalid MSDF kerning group");
                float advance = group.get(0).getAsFloat();
                JsonArray lefts = group.get(1).getAsJsonArray();
                JsonArray rights = group.get(2).getAsJsonArray();
                if (!Float.isFinite(advance) || advance == 0.0f || lefts.size() == 0 || rights.size() == 0) {
                    throw new IllegalArgumentException("Invalid MSDF kerning group");
                }
                for (JsonElement left : lefts) {
                    for (JsonElement right : rights) {
                        addKerning(kerning, glyphs, left.getAsInt(), right.getAsInt(), advance);
                    }
                }
            }
        } else if (pairs != null) {
            for (JsonElement element : pairs) {
                JsonObject pair = element.getAsJsonObject();
                addKerning(kerning, glyphs, pair.get("unicode1").getAsInt(),
                        pair.get("unicode2").getAsInt(), pair.get("advance").getAsFloat());
            }
        }
        return new MsdfFont(textureId, glyphs, kerning, atlasWidth, atlasHeight, atlasSize, lineHeight, ascender, descender);
    }

    private static void addKerning(Long2FloatOpenHashMap kerning, Map<Integer, Glyph> glyphs,
                                   int left, int right, float advance) {
        long key = pairKey(left, right);
        if (!Float.isFinite(advance) || !glyphs.containsKey(left) || !glyphs.containsKey(right) || kerning.containsKey(key)) {
            throw new IllegalArgumentException("Invalid or duplicate MSDF kerning pair: " + left + ", " + right);
        }
        kerning.put(key, advance);
    }

    private static Glyph chooseFallback(Map<Integer, Glyph> glyphs) {
        Glyph glyph = glyphs.get(0xFFFD);
        if (glyph != null) return glyph;
        glyph = glyphs.get((int) '?');
        if (glyph != null) return glyph;
        glyph = glyphs.get((int) ' ');
        if (glyph != null) return glyph;
        return null;
    }

    private static float getFloat(JsonObject object, String key, float fallback) {
        return object != null && object.has(key) ? object.get(key).getAsFloat() : fallback;
    }

    private static long pairKey(int left, int right) {
        return ((long) left << 21) | right;
    }

    float kerning(int left, int right) { return kerning.get(pairKey(left, right)); }
    Collection<Glyph> glyphs() { return glyphs.values(); }
    public Identifier texture() { return texture; }
    public Glyph glyphOrNull(int codepoint) { return glyphs.get(codepoint); }
    public Glyph fallbackGlyph() { return fallbackGlyph; }
    public Glyph glyph(int codepoint) {
        Glyph glyph = glyphs.get(codepoint);
        return glyph != null ? glyph : fallbackGlyph;
    }
    public float atlasWidth() { return atlasWidth; }
    public float atlasHeight() { return atlasHeight; }
    public float atlasSize() { return atlasSize; }
    public float lineHeight() { return lineHeight; }
    public float ascender() { return ascender; }
    public float descender() { return descender; }
}
