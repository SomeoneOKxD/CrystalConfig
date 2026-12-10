package dev.someoneok.crystalconfig.render;

//? if >=26.3 && <26.4 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
//? if <26.2 {
import com.mojang.blaze3d.vertex.VertexFormat;
//?}
//? if >=26.2 && <26.3 {
/*import com.mojang.blaze3d.PrimitiveTopology;
*///?}
//? if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
*///?}
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import java.util.Optional;
*///?}
import net.minecraft.resources.Identifier;

public final class SdfUiRender {
    //? if <26.4 {
    public static final RenderPipeline SDF_RECT_PIPELINE =
            RenderPipelines.register(
                    RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
    //?} else {
    /*public static final GuiPipeline SDF_RECT_PIPELINE =
            guiPipeline(
                    RenderPipeline.builder()
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.WRITE_ALL))
                            .withDepthStencilState(Optional.empty())
    *///?}
                            .withLocation(Identifier.fromNamespaceAndPath("crystalconfig", "sdf_rect"))
                            .withVertexShader(Identifier.fromNamespaceAndPath("crystalconfig", "core/sdf_rect"))
                            .withFragmentShader(Identifier.fromNamespaceAndPath("crystalconfig", "core/sdf_rect"))
                            //? if <26.2 {
                            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                            //?} else {
                            /*.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                            .withPrimitiveTopology(PrimitiveTopology.QUADS)
                            *///?}
                            .withCull(false)
                            .build()
            );

    //? if <26.4 {
    public static final RenderPipeline MSDF_TEXT_PIPELINE =
            RenderPipelines.register(
                    RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
    //?} else {
    /*public static final GuiPipeline MSDF_TEXT_PIPELINE =
            guiPipeline(
                    RenderPipeline.builder()
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                            .withColorTargetState(new ColorTargetState(Optional.of(BlendFunction.TRANSLUCENT), ColorTargetState.WRITE_ALL))
                            .withDepthStencilState(Optional.empty())
    *///?}
                            .withLocation(Identifier.fromNamespaceAndPath("crystalconfig", "msdf_text"))
                            .withVertexShader(Identifier.fromNamespaceAndPath("crystalconfig", "core/msdf_text"))
                            .withFragmentShader(Identifier.fromNamespaceAndPath("crystalconfig", "core/msdf_text"))
                            //? if <26.2 {
                            .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                            //?} else {
                            /*.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                            .withPrimitiveTopology(PrimitiveTopology.QUADS)
                            *///?}
                            .withCull(false)
                            .build()
            );

    //? if >=26.4 {
    /*private static GuiPipeline guiPipeline(RenderPipeline pipeline) {
        return GuiPipeline.of(() -> pipeline);
    }
    *///?}

    private SdfUiRender() {}
}