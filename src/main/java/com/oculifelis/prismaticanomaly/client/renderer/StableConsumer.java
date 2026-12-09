package com.oculifelis.prismaticanomaly.client.renderer;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * A vertex consumer that looks its buffer up again at the start of each vertex. Render types that are not fixed share
 * one buffer, so asking for another type ends the previous builder; holding on to a plain consumer across helper
 * calls that switch types would then write into a finished builder.
 */
final class StableConsumer implements VertexConsumer {
    private final MultiBufferSource buffers;
    private final RenderType type;
    private VertexConsumer current;

    StableConsumer(MultiBufferSource buffers, RenderType type) {
        this.buffers = buffers;
        this.type = type;
    }

    static VertexConsumer of(MultiBufferSource buffers, RenderType type) {
        return new StableConsumer(buffers, type);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        current = buffers.getBuffer(type);
        current.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        current.setColor(r, g, b, a);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        current.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        current.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        current.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        current.setNormal(x, y, z);
        return this;
    }
}
