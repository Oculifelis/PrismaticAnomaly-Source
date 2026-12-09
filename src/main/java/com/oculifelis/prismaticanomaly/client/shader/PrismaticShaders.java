package com.oculifelis.prismaticanomaly.client.shader;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.oculifelis.prismaticanomaly.PrismaticAnomalyMod;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public final class PrismaticShaders {
    public static final ResourceLocation FALLBACK_TEXTURE =
            PrismaticAnomalyMod.id("textures/entity/prismatic_rift_fallback.png");
    public static final ResourceLocation PLASMA_BEAM_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/plasma_beam.png");
    public static final ResourceLocation IRIDESCENT_TENDRILS_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/iridescent_tendrils.png");
    public static final ResourceLocation GLOW_RING_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/glow_ring.png");
    public static final ResourceLocation STAR_GLOW_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/star_glow.png");
    public static final ResourceLocation LIGHTNING_ARC_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/lightning_arc.png");
    public static final ResourceLocation SINGULARITY_FALLBACK_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/singularity_fallback.png");
    public static final ResourceLocation AFTERBURN_FALLBACK_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/prismatic_afterburn.png");
    public static final ResourceLocation WHITE_TEXTURE = PLASMA_BEAM_TEXTURE;
    public static final ResourceLocation BOW_STRING_FALLBACK_TEXTURE =
            PrismaticAnomalyMod.id("textures/fx/bow_string_soft.png");

    @Nullable private static volatile ShaderInstance riftShader;
    @Nullable private static volatile ShaderInstance beamShader;
    @Nullable private static volatile ShaderInstance singularityShader;
    @Nullable private static volatile ShaderInstance afterburnShader;
    @Nullable private static volatile ShaderInstance hyperfoldShader;
    @Nullable private static volatile ShaderInstance bowStringShader;

    private static RenderType additiveType(String name, Supplier<ShaderInstance> supplier) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(supplier))
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false)
        );
    }

    private static final RenderType PRISMATIC_RIFT_TYPE = additiveType("prismatic_anomaly_rift", PrismaticShaders::getRiftShader);
    private static final RenderType PRISMATIC_BEAM_TYPE = additiveType("prismatic_anomaly_beam", PrismaticShaders::getBeamShader);
    private static final RenderType PRISMATIC_SINGULARITY_TYPE = additiveType("prismatic_anomaly_singularity", PrismaticShaders::getSingularityShader);
    private static final RenderType PRISMATIC_AFTERBURN_TYPE = additiveType("prismatic_anomaly_afterburn", PrismaticShaders::getAfterburnShader);
    private static final RenderType PRISMATIC_HYPERFOLD_TYPE = additiveType("prismatic_anomaly_hyperfold", PrismaticShaders::getHyperfoldShader);
    private static final RenderType PRISMATIC_BOW_STRING_TYPE = additiveType("prismatic_anomaly_bow_string", PrismaticShaders::getBowStringShader);

    public static void setRiftShader(@Nullable ShaderInstance s) { riftShader = s; }
    @Nullable public static ShaderInstance getRiftShader() { return riftShader; }

    public static void setBeamShader(@Nullable ShaderInstance s) { beamShader = s; }
    @Nullable public static ShaderInstance getBeamShader() { return beamShader; }

    public static void setSingularityShader(@Nullable ShaderInstance s) { singularityShader = s; }
    @Nullable public static ShaderInstance getSingularityShader() { return singularityShader; }

    public static void setAfterburnShader(@Nullable ShaderInstance s) { afterburnShader = s; }
    @Nullable public static ShaderInstance getAfterburnShader() { return afterburnShader; }

    public static boolean shouldUseCustomShader() { return riftShader != null && !IrisCompat.isShaderPackActive(); }
    public static boolean shouldUseCustomBeamShader() { return beamShader != null && !IrisCompat.isShaderPackActive(); }
    public static boolean shouldUseCustomSingularityShader() { return singularityShader != null && !IrisCompat.isShaderPackActive(); }
    public static boolean shouldUseCustomAfterburnShader() { return afterburnShader != null && !IrisCompat.isShaderPackActive(); }

    public static RenderType getRiftRenderType() {
        return shouldUseCustomShader() ? PRISMATIC_RIFT_TYPE : PrismaticRenderTypes.additiveGlow(FALLBACK_TEXTURE);
    }

    public static RenderType getBeamRenderType() {
        return shouldUseCustomBeamShader() ? PRISMATIC_BEAM_TYPE : PrismaticRenderTypes.additiveGlow(PLASMA_BEAM_TEXTURE);
    }

    public static RenderType getSingularityRenderType() {
        return shouldUseCustomSingularityShader() ? PRISMATIC_SINGULARITY_TYPE : PrismaticRenderTypes.additiveGlow(SINGULARITY_FALLBACK_TEXTURE);
    }

    public static void setHyperfoldShader(@Nullable ShaderInstance s) { hyperfoldShader = s; }
    @Nullable public static ShaderInstance getHyperfoldShader() { return hyperfoldShader; }
    public static boolean shouldUseCustomHyperfoldShader() { return hyperfoldShader != null && !IrisCompat.isShaderPackActive(); }
    public static RenderType getHyperfoldRenderType() {
        return shouldUseCustomHyperfoldShader() ? PRISMATIC_HYPERFOLD_TYPE : PrismaticRenderTypes.additiveGlow(SINGULARITY_FALLBACK_TEXTURE);
    }

    public static void setBowStringShader(@Nullable ShaderInstance s) { bowStringShader = s; }
    @Nullable public static ShaderInstance getBowStringShader() { return bowStringShader; }
    public static boolean shouldUseCustomBowStringShader() { return bowStringShader != null && !IrisCompat.isShaderPackActive(); }
    /** The Spectrum Longbow's string; under a shader pack, a plain soft line tinted per vertex. */
    public static RenderType getBowStringRenderType() {
        return shouldUseCustomBowStringShader() ? PRISMATIC_BOW_STRING_TYPE : PrismaticRenderTypes.additiveGlow(BOW_STRING_FALLBACK_TEXTURE);
    }

    public static RenderType getAfterburnRenderType() {
        return shouldUseCustomAfterburnShader() ? PRISMATIC_AFTERBURN_TYPE : PrismaticRenderTypes.additiveGlow(AFTERBURN_FALLBACK_TEXTURE);
    }

    private PrismaticShaders() {}
}
