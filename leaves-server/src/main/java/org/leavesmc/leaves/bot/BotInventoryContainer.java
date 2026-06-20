package org.leavesmc.leaves.bot;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.bukkit.entity.HumanEntity;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;

public class BotInventoryContainer extends Inventory {

    public static final String GUI_TAG = "Leaves.Bot.Gui";
    public static final String CONTROL_TAG = "Leaves.Bot.Gui.Control";

    private static final ItemStack placeholderButton;
    private static final ItemStack activeHotbarButton;
    private static final ItemStack controlStopButton;
    private static final ItemStack modeToggleButton;
    private static final ItemStack swapHandsButton;
    private static final ItemStack dropButton;
    private static final ItemStack attackButton;
    private static final ItemStack attackIntervalButton;
    private static final ItemStack useButton;
    private static final ItemStack jumpButton;
    private static final ItemStack sneakButton;
    private static final ItemStack lookButton;
    private static final ItemStack dismountButton;
    private static final ItemStack moveButton;
    private static final ItemStack enderChestButton;

    static {
        placeholderButton = createButton(Items.STRUCTURE_VOID, Component.empty(), "placeholder");
        activeHotbarButton = createButton(Items.BARRIER, Component.literal("Selected Hotbar Slot").withStyle(ChatFormatting.RED), "hotbar_active");
        controlStopButton = createButton(Items.BARRIER, Component.literal("Stop All Actions").withStyle(ChatFormatting.RED), "stop");
        modeToggleButton = createButton(Items.COMPASS, Component.literal("Toggle Action/Hotbar Row").withStyle(ChatFormatting.YELLOW), "toggle_mode");
        swapHandsButton = createButton(Items.SHIELD, Component.literal("Swap Main/Offhand").withStyle(ChatFormatting.YELLOW), "swap_hands");
        dropButton = createButton(Items.LAVA_BUCKET, Component.literal("Drop Held Item").withStyle(ChatFormatting.RED), "drop");
        attackButton = createButton(Items.IRON_SWORD, Component.literal("Attack").withStyle(ChatFormatting.RED), "attack");
        attackIntervalButton = createButton(Items.GOLDEN_SWORD, Component.literal("Timed Attack").withStyle(ChatFormatting.GOLD), "attack_interval");
        useButton = createButton(Items.BOW, Component.literal("Use / Right Click").withStyle(ChatFormatting.GREEN), "use");
        jumpButton = createButton(Items.FEATHER, Component.literal("Jump").withStyle(ChatFormatting.AQUA), "jump");
        sneakButton = createButton(Items.LEATHER_BOOTS, Component.literal("Sneak Toggle").withStyle(ChatFormatting.BLUE), "sneak");
        lookButton = createButton(Items.ENDER_EYE, Component.literal("Look At Viewer").withStyle(ChatFormatting.LIGHT_PURPLE), "look");
        dismountButton = createButton(Items.SADDLE, Component.literal("Dismount").withStyle(ChatFormatting.GOLD), "dismount");
        moveButton = createButton(Items.DIAMOND_BOOTS, Component.literal("Move Forward / Sprint").withStyle(ChatFormatting.GREEN), "move");
        enderChestButton = createButton(Items.ENDER_CHEST, Component.literal("Open Ender Chest").withStyle(ChatFormatting.DARK_PURPLE), "ender_chest");
    }

    private final Inventory original;
    private final ServerBot bot;
    private final HumanEntity viewer;
    private RowMode rowMode;

    public BotInventoryContainer(ServerBot bot, Inventory original, HumanEntity viewer) {
        super(original.player, original.equipment);
        this.bot = bot;
        this.original = original;
        this.viewer = viewer;
        this.rowMode = RowMode.ACTIONS;
    }

    @Override
    public int getContainerSize() {
        return 54;
    }

    @Override
    @Nonnull
    public ItemStack getItem(int slot) {
        int realSlot = convertSlot(slot);
        if (realSlot == -999) {
            return getButtonItem(slot);
        }
        return original.getItem(realSlot);
    }

    public int convertSlot(int slot) {
        return switch (slot) {
            // Offhand
            case 7 -> 40;

            // Equipment slot start at 36
            case 1 -> EquipmentSlot.HEAD.getIndex() + 36;
            case 2 -> EquipmentSlot.CHEST.getIndex() + 36;
            case 3 -> EquipmentSlot.LEGS.getIndex() + 36;
            case 4 -> EquipmentSlot.FEET.getIndex() + 36;

            // Inventory storage
            case 18, 19, 20, 21, 22, 23, 24, 25, 26,
                 27, 28, 29, 30, 31, 32, 33, 34, 35,
                 36, 37, 38, 39, 40, 41, 42, 43, 44 -> slot - 9;

            // Hotbar, 45 -> Mainhand (0)
            case 45, 46, 47, 48, 49, 50, 51, 52, 53 -> slot - 45;

            // Buttons
            default -> -999;
        };
    }

    public boolean isControlSlot(int slot) {
        return convertSlot(slot) == -999;
    }

    public @NotNull ServerBot getBot() {
        return this.bot;
    }

    public @NotNull HumanEntity getViewer() {
        return this.viewer;
    }

    public @NotNull RowMode getRowMode() {
        return this.rowMode;
    }

    public void toggleRowMode() {
        this.rowMode = this.rowMode == RowMode.ACTIONS ? RowMode.HOTBAR : RowMode.ACTIONS;
    }

    public void setRowMode(@NotNull RowMode rowMode) {
        this.rowMode = rowMode;
    }

    private @NotNull ItemStack getButtonItem(int slot) {
        return switch (slot) {
            case 0 -> controlStopButton;
            case 5 -> swapHandsButton;
            case 8 -> modeToggleButton;
            case 9 -> this.rowMode == RowMode.ACTIONS ? attackButton : hotbarButton(0);
            case 10 -> this.rowMode == RowMode.ACTIONS ? attackIntervalButton : hotbarButton(1);
            case 11 -> this.rowMode == RowMode.ACTIONS ? useButton : hotbarButton(2);
            case 12 -> this.rowMode == RowMode.ACTIONS ? jumpButton : hotbarButton(3);
            case 13 -> this.rowMode == RowMode.ACTIONS ? sneakButton : hotbarButton(4);
            case 14 -> this.rowMode == RowMode.ACTIONS ? lookButton : hotbarButton(5);
            case 15 -> this.rowMode == RowMode.ACTIONS ? dismountButton : hotbarButton(6);
            case 16 -> this.rowMode == RowMode.ACTIONS ? moveButton : hotbarButton(7);
            case 17 -> this.rowMode == RowMode.ACTIONS ? enderChestButton : hotbarButton(8);
            default -> placeholderButton;
        };
    }

    private @NotNull ItemStack hotbarButton(int index) {
        if (this.bot.getBukkitEntity().getInventory().getHeldItemSlot() == index) {
            ItemStack item = activeHotbarButton.copy();
            item.setCount(index + 1);
            return item;
        }
        return createButton(
            Items.STRUCTURE_VOID,
            Component.literal("Switch To Hotbar " + (index + 1)).withStyle(ChatFormatting.YELLOW),
            "hotbar_" + index,
            index + 1
        );
    }

    private static @NotNull ItemStack createButton(net.minecraft.world.item.Item item, Component name, String controlId) {
        return createButton(item, name, controlId, 1);
    }

    private static @NotNull ItemStack createButton(net.minecraft.world.item.Item item, Component name, String controlId, int count) {
        CompoundTag customData = new CompoundTag();
        customData.putBoolean(GUI_TAG, true);
        customData.putString(CONTROL_TAG, controlId);

        DataComponentPatch patch = DataComponentPatch.builder()
            .set(DataComponents.CUSTOM_NAME, name)
            .set(DataComponents.CUSTOM_DATA, CustomData.of(customData))
            .build();

        ItemStack button = new ItemStack(item, count);
        button.applyComponents(patch);
        return button;
    }

    public enum RowMode {
        ACTIONS,
        HOTBAR
    }

    @Override
    @Nonnull
    public ItemStack removeItem(int slot, int amount) {
        int realSlot = convertSlot(slot);
        if (realSlot == -999) {
            // Don't remove buttons
            return ItemStack.EMPTY;
        }
        ItemStack removed = original.removeItem(realSlot, amount);
        player.detectEquipmentUpdates();
        return removed;
    }

    @Override
    @Nonnull
    public ItemStack removeItemNoUpdate(int slot) {
        int realSlot = convertSlot(slot);
        if (realSlot == -999) {
            // Don't remove buttons
            return ItemStack.EMPTY;
        }
        return original.removeItemNoUpdate(realSlot);
    }

    @Override
    public void setItem(int slot, @Nonnull ItemStack stack) {
        int realSlot = convertSlot(slot);
        if (realSlot == -999) {
            // Don't modify buttons
            return;
        }
        original.setItem(realSlot, stack);
        player.detectEquipmentUpdates();
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        if (this.player.isRemoved()) {
            return false;
        }
        return !(player.distanceToSqr(this.player) > 64.0);
    }
}
