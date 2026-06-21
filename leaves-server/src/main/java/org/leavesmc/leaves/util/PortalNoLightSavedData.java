package org.leavesmc.leaves.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class PortalNoLightSavedData extends SavedData {

    private static final Codec<NoLightBox> BOX_CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("min_x").forGetter(NoLightBox::minX),
        Codec.INT.fieldOf("min_y").forGetter(NoLightBox::minY),
        Codec.INT.fieldOf("min_z").forGetter(NoLightBox::minZ),
        Codec.INT.fieldOf("max_x").forGetter(NoLightBox::maxX),
        Codec.INT.fieldOf("max_y").forGetter(NoLightBox::maxY),
        Codec.INT.fieldOf("max_z").forGetter(NoLightBox::maxZ)
    ).apply(instance, NoLightBox::new));
    private static final Codec<PortalNoLightSavedData> CODEC = BOX_CODEC.listOf()
        .fieldOf("regions")
        .codec()
        .xmap(PortalNoLightSavedData::new, data -> data.regions);
    public static final SavedDataType<PortalNoLightSavedData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("leaves", "portal_no_light"),
        PortalNoLightSavedData::new,
        CODEC,
        DataFixTypes.NONE
    );

    private final List<NoLightBox> regions;

    public PortalNoLightSavedData() {
        this(new ArrayList<>());
    }

    private PortalNoLightSavedData(List<NoLightBox> regions) {
        this.regions = new ArrayList<>(regions);
    }

    public static @NotNull PortalNoLightSavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean isPortalLightDisabled(@NotNull BlockPos pos) {
        for (NoLightBox region : this.regions) {
            if (region.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    public int setRegion(@NotNull BlockPos first, @NotNull BlockPos second, boolean disabled) {
        NoLightBox target = NoLightBox.from(first, second);
        boolean changed;
        if (disabled) {
            changed = !this.regions.contains(target) && this.regions.add(target);
        } else {
            changed = this.regions.remove(target);
        }
        if (changed) {
            this.setDirty();
        }
        return changed ? 1 : 0;
    }

    public int getRegionCount() {
        return this.regions.size();
    }

    public Set<ChunkPos> getTouchedChunks(@NotNull BlockPos first, @NotNull BlockPos second) {
        NoLightBox box = NoLightBox.from(first, second);
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        for (int chunkX = SectionCoord.blockToSectionCoord(box.minX); chunkX <= SectionCoord.blockToSectionCoord(box.maxX); chunkX++) {
            for (int chunkZ = SectionCoord.blockToSectionCoord(box.minZ); chunkZ <= SectionCoord.blockToSectionCoord(box.maxZ); chunkZ++) {
                chunks.add(new ChunkPos(chunkX, chunkZ));
            }
        }
        return chunks;
    }

    private record NoLightBox(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        private static NoLightBox from(BlockPos first, BlockPos second) {
            return new NoLightBox(
                Math.min(first.getX(), second.getX()),
                Math.min(first.getY(), second.getY()),
                Math.min(first.getZ(), second.getZ()),
                Math.max(first.getX(), second.getX()),
                Math.max(first.getY(), second.getY()),
                Math.max(first.getZ(), second.getZ())
            );
        }

        private boolean contains(BlockPos pos) {
            return pos.getX() >= this.minX && pos.getX() <= this.maxX
                && pos.getY() >= this.minY && pos.getY() <= this.maxY
                && pos.getZ() >= this.minZ && pos.getZ() <= this.maxZ;
        }
    }

    private static final class SectionCoord {
        private static int blockToSectionCoord(int coord) {
            return coord >> 4;
        }
    }
}
