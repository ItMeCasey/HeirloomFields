package com.itmecasey.heirloomfields.client;

import com.itmecasey.heirloomfields.version.Game;
import com.itmecasey.heirloomfields.BenchBlock;
import com.itmecasey.heirloomfields.BenchBlockEntity;
import com.itmecasey.heirloomfields.CompostBlock;
import com.itmecasey.heirloomfields.CompostBlockEntity;
import com.itmecasey.heirloomfields.FieldsContent;
import com.itmecasey.heirloomfields.SeedCaseBlockEntity;
import com.itmecasey.heirloomfields.StationBlock;
import com.itmecasey.heirloomfields.StationBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws what a block holds, on or in it: the real items, more of them for a fuller stack. Places are in pixels of the block
 * as its model is built (the bench's before it is turned).
 */
public final class HeldItemsRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, HeldItemsRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        /** Degrees the whole layout is turned with the block. */
        float turn;
        final List<Piece> pieces = new ArrayList<>();
    }

    /** One drawn item: where its underside is, how wide it is in blocks, and how it sits. */
    private record Piece(ItemStackRenderState item, float x, float y, float z, float size, float yaw, Sit sit) {
    }

    private enum Sit {
        /** Flat on a surface. */
        LIE,
        /** Upright, facing the way its yaw says (0 is south). */
        STAND
    }

    /** Heap surfaces of a filling compost bin, by fill; a finished one is higher. */
    private static final float[] HEAP = {3.0F, 3.0F, 5.5F, 8.0F, 10.5F};
    private static final float READY_HEAP = 12.0F;
    private static final float[] BENCH_X = {13.0F, 8.2F, 3.2F};
    private static final float[][] MILL_PLACES = {{5.6F, 5.6F}, {5.6F, 10.4F}, {10.4F, 10.6F}, {10.4F, 5.4F}};
    private static final float[][] MILL_INPUT_PLACES = {MILL_PLACES[0], MILL_PLACES[1]};
    private static final float[][] MILL_RESULT_PLACES = {MILL_PLACES[2], MILL_PLACES[3]};
    private static final float[][] MORTAR_PLACES = {{6.0F, 6.0F}, {6.0F, 10.0F}, {10.0F, 10.0F}, {10.0F, 6.0F}};
    private static final float[][] MORTAR_INPUT_PLACES = {MORTAR_PLACES[0], MORTAR_PLACES[1]};
    private static final float[][] MORTAR_RESULT_PLACES = {MORTAR_PLACES[2], MORTAR_PLACES[3]};
    private static final float[][] STATION_BYPRODUCT_PLACE = {{8.0F, 4.8F}};
    private static final float[][] THRESH_ALL_PLACES = {{5.0F, 5.0F}, {11.0F, 11.0F}, {11.0F, 5.0F}, {5.0F, 11.0F}, {8.0F, 8.0F}};
    private static final float[][] THRESH_INPUT_PLACES = {{5.0F, 5.0F}, {11.0F, 5.0F}, {8.0F, 5.6F}};
    private static final float[][] THRESH_RESULT_PLACES = {{5.0F, 11.0F}, {6.4F, 10.2F}};
    private static final float[][] THRESH_BYPRODUCT_PLACES = {{11.0F, 11.0F}, {9.8F, 10.2F}};
    private static final float[][] COMPOST_PLACES = {{8.0F, 8.0F}, {5.0F, 11.0F}, {11.0F, 5.0F}, {11.0F, 11.0F}, {5.0F, 5.0F},
            {8.0F, 4.8F}, {4.8F, 8.0F}, {11.2F, 8.0F}};

    private final ItemModelResolver resolver;

    public HeldItemsRenderer(BlockEntityRendererProvider.Context context) {
        this.resolver = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T block, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(block, state, partialTicks, camera, breaking);
        state.pieces.clear();
        state.turn = 0.0F;
        if (block instanceof BenchBlockEntity bench && bench.getBlockState().hasProperty(BenchBlock.FACING)) {
            state.turn = 180.0F - bench.getBlockState().getValue(BenchBlock.FACING).toYRot();
            bench(bench, state);
        } else if (block instanceof StationBlockEntity station && station.getBlockState().getBlock() instanceof StationBlock kind) {
            if (kind.kind == FieldsContent.MILLING) {
                mill(station, state);
            } else if (kind.kind == FieldsContent.GRINDING) {
                mortar(station, state);
            } else {
                threshing(station, state);
            }
        } else if (block instanceof CompostBlockEntity bin && bin.getBlockState().getBlock() instanceof CompostBlock) {
            compost(bin, state);
        } else if (block instanceof SeedCaseBlockEntity box) {
            seedCase(box, state);
        }
    }

    /** The two parents and the bred seeds along the free front strip of the bench's left half, in that order. */
    private void bench(BenchBlockEntity bench, State state) {
        for (int slot = 0; slot < BENCH_X.length; slot++) {
            ItemStack stack = bench.getItem(slot);
            for (int i = 0; i < copies(stack, 4); i++) {
                add(state, bench, stack, BENCH_X[slot] + (i % 2) * 0.3F, 12.5F + i * 0.34F, 2.9F + (i / 2) * 0.4F, 0.27F, i * 35.0F - 10.0F, Sit.LIE);
            }
        }
    }

    /** The load lies on the upper stone round the hub; waiting flour shares the top with it. */
    private void mill(StationBlockEntity mill, State state) {
        shared(state, mill, MILL_PLACES, MILL_INPUT_PLACES, MILL_RESULT_PLACES, 11.0F);
    }

    /** Everything lies in the bowl, higher up the fuller the load is. */
    private void mortar(StationBlockEntity mortar, State state) {
        float heap = 4.0F + 2.5F * mortar.input().getCount() / 64.0F;
        shared(state, mortar, MORTAR_PLACES, MORTAR_INPUT_PLACES, MORTAR_RESULT_PLACES, heap);
    }

    /**
     * On top of a station where everything must be seen from above: the load takes all four places until something is made,
     * then the first two, with what was made on the other two and a byproduct between them.
     */
    private void shared(State state, StationBlockEntity station, float[][] places, float[][] inputPlaces, float[][] resultPlaces, float surface) {
        if (station.result().isEmpty() && station.byproduct().isEmpty()) {
            pile(state, station, station.input(), places, surface, 0.25F);
            return;
        }
        pile(state, station, station.input(), inputPlaces, surface, 0.25F);
        pile(state, station, station.result(), resultPlaces, surface + 0.05F, 0.25F);
        pile(state, station, station.byproduct(), STATION_BYPRODUCT_PLACE, surface + 0.7F, 0.25F);
    }

    /** Sheaves lie on the block; threshed grain and straw take the front. */
    private void threshing(StationBlockEntity block, State state) {
        if (block.result().isEmpty() && block.byproduct().isEmpty()) {
            pile(state, block, block.input(), THRESH_ALL_PLACES, 6.0F, 0.37F);
            return;
        }
        pile(state, block, block.input(), THRESH_INPUT_PLACES, 6.0F, 0.34F);
        pile(state, block, block.result(), THRESH_RESULT_PLACES, 6.02F, 0.34F);
        pile(state, block, block.byproduct(), THRESH_BYPRODUCT_PLACES, 6.04F, 0.34F);
    }

    /** The last things thrown in lie on the heap; a finished bin shows its compost. */
    private void compost(CompostBlockEntity bin, State state) {
        int stage = bin.getBlockState().getValue(CompostBlock.STAGE);
        if (stage == 2) {
            ItemStack out = bin.output();
            for (int i = 0; i < Math.min(out.getCount(), 4); i++) {
                add(state, bin, out, COMPOST_PLACES[i][0], READY_HEAP + i * 0.1F, COMPOST_PLACES[i][1], 0.33F, i * 75.0F, Sit.LIE);
            }
        } else if (stage == 1) {
            float top = HEAP[bin.getBlockState().getValue(CompostBlock.FILL)];
            List<ItemStack> scraps = bin.scraps();
            for (int i = 0; i < Math.min(scraps.size(), COMPOST_PLACES.length); i++) {
                add(state, bin, scraps.get(i), COMPOST_PLACES[i][0], top + i * 0.12F, COMPOST_PLACES[i][1], 0.33F, i * 75.0F, Sit.LIE);
            }
        }
    }

    /** Five slots on the lower shelf and four on the upper, every other one set back. */
    private void seedCase(SeedCaseBlockEntity box, State state) {
        for (int slot = 0; slot < SeedCaseBlockEntity.SLOTS; slot++) {
            boolean upper = slot >= 5;
            float x = upper ? 4.2F + (slot - 5) * 2.55F : 2.9F + slot * 2.55F;
            add(state, box, box.seed(slot), x, upper ? 8.5F : 2.0F, slot % 2 == 0 ? 6.4F : 4.6F, 0.28F, 0.0F, Sit.STAND);
        }
    }

    /** One item at each place in turn, more for a bigger stack, and a second layer once the places are used up. */
    private void pile(State state, BlockEntity block, ItemStack stack, float[][] places, float surface, float size) {
        for (int i = 0; i < copies(stack, Math.max(4, places.length)); i++) {
            float[] place = places[i % places.length];
            add(state, block, stack, place[0], surface + (i / places.length) * (size + 0.04F) + i % places.length * 0.03F, place[1], size,
                    i * 75.0F + 20.0F, Sit.LIE);
        }
    }

    /** How many items stand for a stack: one for a single item, all {@code most} for a full stack. */
    private static int copies(ItemStack stack, int most) {
        return stack.isEmpty() ? 0 : 1 + Math.min(most - 1, Math.ceilDiv((stack.getCount() - 1) * (most - 1), 63));
    }

    private void add(State state, BlockEntity block, ItemStack stack, float x, float y, float z, float size, float yaw, Sit sit) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStackRenderState item = new ItemStackRenderState();
        resolver.updateForTopItem(item, stack, ItemDisplayContext.FIXED, block.getLevel(), null,
                (int) block.getBlockPos().asLong() + state.pieces.size());
        state.pieces.add(new Piece(item, x, y, z, size, yaw, sit));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.pieces.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        Game.rotate(pose, Axis.YP, state.turn);
        pose.translate(-0.5F, 0.0F, -0.5F);
        for (Piece piece : state.pieces) {
            pose.pushPose();
            pose.translate(piece.x() / 16.0F, piece.y() / 16.0F, piece.z() / 16.0F);
            Game.rotate(pose, Axis.YP, piece.yaw());
            if (piece.item().usesBlockLight()) {
                // a block's model is half a block wide here and stands on its own underside
                float size = piece.size() * 1.3F;
                pose.translate(0.0F, (float) -piece.item().getModelBoundingBox().minY * size, 0.0F);
                pose.scale(size, size, size);
            } else if (piece.sit() == Sit.LIE) {
                // a flat item is a sixteenth as thick as it is wide
                pose.translate(0.0F, piece.size() / 32.0F + 0.001F, 0.0F);
                Game.rotate(pose, Axis.XP, 90.0F);
                pose.scale(piece.size(), piece.size(), piece.size());
            } else {
                pose.translate(0.0F, piece.size() / 2.0F, 0.0F);
                Game.rotate(pose, Axis.YP, 180.0F);
                pose.scale(piece.size(), piece.size(), piece.size());
            }
            piece.item().submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
