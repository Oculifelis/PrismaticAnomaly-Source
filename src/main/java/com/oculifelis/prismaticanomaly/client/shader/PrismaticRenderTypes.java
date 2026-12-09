package com.oculifelis.prismaticanomaly.client.shader;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * True additive (SRC_ALPHA, ONE) depth-write-disabled RenderTypes for all spell FX textures.
 * Works identically with vanilla rendering and Iris/Oculus shaderpacks without ugly alpha-sorting seams.
 */
public final class PrismaticRenderTypes {
    private static final Map<ResourceLocation, RenderType> ADDITIVE_CACHE = new ConcurrentHashMap<>();

    public static RenderType additiveGlow(ResourceLocation texture) {
        return ADDITIVE_CACHE.computeIfAbsent(texture, tex -> RenderType.create(
                "prismatic_additive_" + tex.getPath().replace('/', '_').replace('.', '_'),
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.ADDITIVE_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(false)
        ));
    }

    private static final Map<ResourceLocation, RenderType> SOFT_ADDITIVE_CACHE = new ConcurrentHashMap<>();

    /** Additive light scaled by texture and vertex alpha. */
    public static RenderType softAdditiveGlow(ResourceLocation texture) {
        return SOFT_ADDITIVE_CACHE.computeIfAbsent(texture, tex -> RenderType.create(
                "prismatic_soft_additive_" + tex.getPath().replace('/', '_').replace('.', '_'),
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_EYES_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .createCompositeState(false)));
    }

    private static final Map<ResourceLocation, RenderType> TRANSLUCENT_CACHE = new ConcurrentHashMap<>();

    /** See-through, full bright and no depth write, so overlapping flame strands blend instead of cutting each other. */
    public static RenderType translucentGlow(ResourceLocation texture) {
        return TRANSLUCENT_CACHE.computeIfAbsent(texture, tex -> RenderType.create(
                "prismatic_translucent_" + tex.getPath().replace('/', '_').replace('.', '_'),
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                256,
                false,
                true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(tex, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(false)
        ));
    }

    private PrismaticRenderTypes() {}
}
