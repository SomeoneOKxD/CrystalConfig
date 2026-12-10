package dev.someoneok.crystalconfig.render.text;

//? if <26.3 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
//? if >=26.3 && <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?}
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?}
import com.mojang.blaze3d.systems.RenderSystem;
//? if <26.3 {
import com.mojang.blaze3d.textures.FilterMode;
//?} else {
/*import com.mojang.renderpearl.api.textures.FilterMode;
*///?}
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.someoneok.crystalconfig.render.SdfUiRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

record MsdfTextRunRenderState(
        Matrix3x2f pose,
        MsdfTextLayout.Run run,
        float x,
        float y,
        float size,
        int color,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {
    private static CachedTextureSetup cachedTextureSetup;

    MsdfTextRunRenderState(Matrix3x2f pose, MsdfTextLayout.Run run, float x, float y, float size,
                           int color, @Nullable ScreenRectangle scissorArea) {
        this(pose, run, x, y, size, color, scissorArea, createBounds(run, pose, x, y, size, scissorArea));
    }

    static void clearTextureSetups() { cachedTextureSetup = null; }

    @Override
    //? if <26.4 {
    public RenderPipeline pipeline() {
    //?} else {
    /*public GuiPipeline pipeline() {
    *///?}
        return SdfUiRender.MSDF_TEXT_PIPELINE;
    }

    @Override
    public TextureSetup textureSetup() {
        Identifier texture = run.texture();
        var tex = Minecraft.getInstance().getTextureManager().getTexture(texture);
        //? if <26.4 {
        var textureView = tex.getTextureView();
        //?} else {
        /*var textureView = tex.textureView();
        *///?}

        CachedTextureSetup cached = cachedTextureSetup;
        if (cached != null && cached.textureView() == textureView) {
            return cached.textureSetup();
        }

        TextureSetup setup = TextureSetup.singleTexture(
                textureView,
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
        );
        cachedTextureSetup = new CachedTextureSetup(textureView, setup);
        return setup;
    }

    private record CachedTextureSetup(Object textureView, TextureSetup textureSetup) {}

    @Override
    public void buildVertices(VertexConsumer vertices) {
        for (MsdfTextLayout.Quad q : run.quads()) {
            float x0 = x + q.x0() * size;
            float y0 = y + q.y0() * size;
            float x1 = x + q.x1() * size;
            float y1 = y + q.y1() * size;
            vertex(vertices, x0, y0, q.u0(), q.v0());
            vertex(vertices, x1, y0, q.u1(), q.v0());
            vertex(vertices, x1, y1, q.u1(), q.v1());
            vertex(vertices, x0, y1, q.u0(), q.v1());
        }
    }

    private void vertex(VertexConsumer vertices, float px, float py, float u, float v) {
        vertices.addVertexWith2DPose(pose, px, py).setUv(u, v).setColor(color);
    }

    private static @Nullable ScreenRectangle createBounds(MsdfTextLayout.Run run, Matrix3x2f pose,
                                                           float x, float y, float size,
                                                           @Nullable ScreenRectangle scissorArea) {
        int left = (int) Math.floor(x + run.minX() * size);
        int top = (int) Math.floor(y + run.minY() * size);
        ScreenRectangle rect = new ScreenRectangle(left, top,
                (int) Math.ceil(x + run.maxX() * size) - left,
                (int) Math.ceil(y + run.maxY() * size) - top).transformMaxBounds(pose);
        return scissorArea != null ? scissorArea.intersection(rect) : rect;
    }
}
