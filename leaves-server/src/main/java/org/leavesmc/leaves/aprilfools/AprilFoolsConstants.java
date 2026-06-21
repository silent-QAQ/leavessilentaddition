package org.leavesmc.leaves.aprilfools;

import net.minecraft.resources.Identifier;
import org.leavesmc.leaves.LeavesConfig;

public final class AprilFoolsConstants {

    public static final String NAMESPACE = "aprilfools";
    public static final Identifier PICKAXE_BLOCK_ID = Identifier.fromNamespaceAndPath(NAMESPACE, "pickaxe_block");
    public static final Identifier PLACE_BLOCK_ID = Identifier.fromNamespaceAndPath(NAMESPACE, "place_block");

    private AprilFoolsConstants() {
    }

    public static boolean isAnyFeatureEnabled() {
        return LeavesConfig.modify.aprilFools.pickaxeBlock || LeavesConfig.modify.aprilFools.placeBlock;
    }
}
