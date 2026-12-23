package de.bausteinchen.utilities.client;

import de.bausteinchen.utilities.BauSteinchenUtilities;
import de.bausteinchen.utilities.block.CopycatBlockEntity;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Wraps a block model and swaps the copycat placeholder texture for the texture of the block
 * stored in the block entity (see {@link CopycatBlockEntity}). Faces with other textures are kept.
 */
public class CopycatModel extends BakedModelWrapper<BakedModel> {
    /** Texture used in the models for all faces that take the copied block's texture. */
    public static final ResourceLocation PLACEHOLDER =
            ResourceLocation.fromNamespaceAndPath(BauSteinchenUtilities.MOD_ID, "block/copycat_base");

    /** Ints per vertex in the block vertex format; the texture coordinates are at index 4 and 5. */
    private static final int VERTEX_SIZE = 8;
    private static final int UV_OFFSET = 4;

    public CopycatModel(BakedModel original) {
        super(original);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
            ModelData data, @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, rand, data, renderType);
        BlockState material = data.get(CopycatBlockEntity.MATERIAL);
        if (material == null) {
            return quads;
        }
        BakedModel materialModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(material);
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            if (quad.getSprite().contents().name().equals(PLACEHOLDER)) {
                result.add(retexture(quad, spriteFor(materialModel, material, quad.getDirection(), rand)));
            } else {
                result.add(quad);
            }
        }
        return result;
    }

    /** The texture the copied block shows on the given side. */
    private static TextureAtlasSprite spriteFor(BakedModel model, BlockState material, Direction side,
            RandomSource rand) {
        List<BakedQuad> sideQuads = model.getQuads(material, side, rand, ModelData.EMPTY, null);
        if (!sideQuads.isEmpty()) {
            return sideQuads.get(0).getSprite();
        }
        List<BakedQuad> otherQuads = model.getQuads(material, null, rand, ModelData.EMPTY, null);
        return otherQuads.isEmpty() ? model.getParticleIcon(ModelData.EMPTY) : otherQuads.get(0).getSprite();
    }

    /** Copies a quad and maps its texture coordinates from the placeholder onto another texture. */
    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite sprite) {
        TextureAtlasSprite old = quad.getSprite();
        int[] vertices = quad.getVertices().clone();
        for (int i = 0; i < vertices.length / VERTEX_SIZE; i++) {
            int u = i * VERTEX_SIZE + UV_OFFSET;
            int v = u + 1;
            float relativeU = (Float.intBitsToFloat(vertices[u]) - old.getU0()) / (old.getU1() - old.getU0());
            float relativeV = (Float.intBitsToFloat(vertices[v]) - old.getV0()) / (old.getV1() - old.getV0());
            vertices[u] = Float.floatToRawIntBits(sprite.getU0() + relativeU * (sprite.getU1() - sprite.getU0()));
            vertices[v] = Float.floatToRawIntBits(sprite.getV0() + relativeV * (sprite.getV1() - sprite.getV0()));
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), sprite, quad.isShade());
    }
}
