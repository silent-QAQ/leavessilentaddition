package org.leavesmc.leaves.bot;

import com.google.common.base.Charsets;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.LeavesConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class BotUtil {

    public static void replenishment(@NotNull ItemStack itemStack, NonNullList<ItemStack> itemStackList) {
        int count = itemStack.getMaxStackSize() / 2;
        if (itemStack.getCount() <= 8 && count > 8) {
            for (ItemStack itemStack1 : itemStackList) {
                if (itemStack1 == ItemStack.EMPTY || itemStack1 == itemStack) {
                    continue;
                }

                if (ItemStack.isSameItemSameComponents(itemStack1, itemStack)) {
                    if (itemStack1.getCount() > count) {
                        itemStack.setCount(itemStack.getCount() + count);
                        itemStack1.setCount(itemStack1.getCount() - count);
                    } else {
                        itemStack.setCount(itemStack.getCount() + itemStack1.getCount());
                        itemStack1.setCount(0);
                    }
                    break;
                }
            }
        }
    }

    public static boolean replenishment(@NotNull ItemStack itemStack, @NotNull List<ItemStack> sources) {
        int count = itemStack.getMaxStackSize() / 2;
        if (itemStack.isEmpty() || itemStack.getCount() > 8 || count <= 8) {
            return false;
        }

        for (ItemStack source : sources) {
            if (source == ItemStack.EMPTY || source == itemStack) {
                continue;
            }

            if (ItemStack.isSameItemSameComponents(source, itemStack)) {
                moveToHand(itemStack, source, count);
                return true;
            }
        }
        return false;
    }

    public static boolean replenishHandFromSources(@NotNull ServerBot bot, @NotNull InteractionHand hand, @NotNull ItemStack template, @NotNull List<ItemStack> sources) {
        if (template.isEmpty()) {
            return false;
        }

        for (ItemStack source : sources) {
            if (source.isEmpty() || source == template || !ItemStack.isSameItemSameComponents(source, template)) {
                continue;
            }

            bot.setItemInHand(hand, takeIntoHand(source, template.getMaxStackSize()));
            return true;
        }
        return false;
    }

    public static boolean replenishmentFromShulkerBoxes(@NotNull ItemStack itemStack, @NotNull List<ItemStack> inventorySources) {
        int count = itemStack.getMaxStackSize() / 2;
        if (itemStack.isEmpty() || itemStack.getCount() > 8 || count <= 8) {
            return false;
        }

        for (ItemStack stack : inventorySources) {
            if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof ShulkerBoxBlock)) {
                continue;
            }
            ItemContainerContents contents = stack.getComponents().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            List<ItemStack> mutable = new ArrayList<>();
            contents.nonEmptyItems().forEach(inner -> mutable.add(inner.create()));

            for (int i = 0; i < mutable.size(); i++) {
                ItemStack inner = mutable.get(i);
                if (inner.isEmpty() || !ItemStack.isSameItemSameComponents(inner, itemStack)) {
                    continue;
                }
                moveToHand(itemStack, inner, count);
                mutable.set(i, inner);
                writeContainerContents(stack, mutable);
                return true;
            }
        }
        return false;
    }

    public static boolean replenishHandFromShulkerBoxes(@NotNull ServerBot bot, @NotNull InteractionHand hand, @NotNull ItemStack template, @NotNull List<ItemStack> inventorySources) {
        if (template.isEmpty()) {
            return false;
        }

        for (ItemStack stack : inventorySources) {
            if (!(stack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof ShulkerBoxBlock)) {
                continue;
            }
            ItemContainerContents contents = stack.getComponents().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            List<ItemStack> mutable = new ArrayList<>();
            contents.nonEmptyItems().forEach(inner -> mutable.add(inner.create()));

            for (int i = 0; i < mutable.size(); i++) {
                ItemStack inner = mutable.get(i);
                if (inner.isEmpty() || !ItemStack.isSameItemSameComponents(inner, template)) {
                    continue;
                }
                bot.setItemInHand(hand, takeIntoHand(inner, template.getMaxStackSize()));
                mutable.set(i, inner);
                writeContainerContents(stack, mutable);
                return true;
            }
        }
        return false;
    }

    public static boolean replenishmentFromContainers(@NotNull ItemStack itemStack, @NotNull List<Container> containers) {
        int count = itemStack.getMaxStackSize() / 2;
        if (itemStack.isEmpty() || itemStack.getCount() > 8 || count <= 8) {
            return false;
        }

        for (Container container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack source = container.getItem(i);
                if (source.isEmpty() || !ItemStack.isSameItemSameComponents(source, itemStack)) {
                    continue;
                }
                moveToHand(itemStack, source, count);
                container.setChanged();
                return true;
            }
        }
        return false;
    }

    public static boolean replenishHandFromContainers(@NotNull ServerBot bot, @NotNull InteractionHand hand, @NotNull ItemStack template, @NotNull List<Container> containers) {
        if (template.isEmpty()) {
            return false;
        }

        for (Container container : containers) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack source = container.getItem(i);
                if (source.isEmpty() || !ItemStack.isSameItemSameComponents(source, template)) {
                    continue;
                }
                bot.setItemInHand(hand, takeIntoHand(source, template.getMaxStackSize()));
                container.setChanged();
                return true;
            }
        }
        return false;
    }

    public static void replaceTool(@NotNull EquipmentSlot slot, @NotNull ServerBot bot) {
        ItemStack itemStack = bot.getItemBySlot(slot);
        for (int i = 0; i < 36; i++) {
            ItemStack itemStack1 = bot.getInventory().getItem(i);
            if (itemStack1 == ItemStack.EMPTY || itemStack1 == itemStack) {
                continue;
            }

            if (itemStack1.getItem().getClass() == itemStack.getItem().getClass() && !isDamage(itemStack1, 10)) {
                ItemStack itemStack2 = itemStack1.copy();
                bot.getInventory().setItem(i, itemStack);
                bot.setItemSlot(slot, itemStack2);
                return;
            }
        }

        for (int i = 0; i < 36; i++) {
            ItemStack itemStack1 = bot.getInventory().getItem(i);
            if (itemStack1 == ItemStack.EMPTY && itemStack1 != itemStack) {
                bot.getInventory().setItem(i, itemStack);
                bot.setItemSlot(slot, ItemStack.EMPTY);
                return;
            }
        }
    }

    public static boolean isDamage(@NotNull ItemStack item, int minDamage) {
        return item.isDamageableItem() && (item.getMaxDamage() - item.getDamageValue()) <= minDamage;
    }

    @NotNull
    public static UUID getBotUUID(@NotNull BotCreateState state) {
        return getBotUUID(state.fullName());
    }

    public static UUID getBotUUID(@NotNull String fullName) {
        return UUID.nameUUIDFromBytes(("Fakeplayer:" + fullName).getBytes(Charsets.UTF_8));
    }

    public static UUID getBotLevel(@NotNull String fullName, BotDataStorage botDataStorage) {
        UUID uuid = getBotUUID(fullName);
        Optional<CompoundTag> tagOptional = botDataStorage.read(uuid.toString());
        if (tagOptional.isEmpty()) {
            return null;
        }
        CompoundTag tag = tagOptional.get();
        Optional<Long> worldUUIDMost = tag.getLong("WorldUUIDMost");
        Optional<Long> worldUUIDLeast = tag.getLong("WorldUUIDLeast");
        if (worldUUIDMost.isEmpty() || worldUUIDLeast.isEmpty()) {
            return null;
        }
        return new UUID(worldUUIDMost.get(), worldUUIDLeast.get());
    }

    public static String getFullName(String inputName) {
        return LeavesConfig.modify.fakeplayer.prefix + inputName + LeavesConfig.modify.fakeplayer.suffix;
    }

    public static boolean isCreateLegal(@NotNull String name) {
        if (!name.matches("^[a-zA-Z0-9_]{4,16}$")) {
            return false;
        }

        if (Bukkit.getPlayerExact(name) != null || BotList.INSTANCE.getBotByName(name) != null) {
            return false;
        }

        if (LeavesConfig.modify.fakeplayer.unableNames.contains(name)) {
            return false;
        }

        return BotList.INSTANCE.bots.size() < LeavesConfig.modify.fakeplayer.limit;
    }

    private static void moveToHand(@NotNull ItemStack hand, @NotNull ItemStack source, int preferredTransfer) {
        int transfer = Math.min(Math.max(preferredTransfer, 1), source.getCount());
        hand.grow(transfer);
        source.shrink(transfer);
    }

    private static @NotNull ItemStack takeIntoHand(@NotNull ItemStack source, int maxStackSize) {
        int transfer = Math.min(Math.max(maxStackSize, 1), source.getCount());
        ItemStack taken = source.copyWithCount(transfer);
        source.shrink(transfer);
        return taken;
    }

    private static void writeContainerContents(@NotNull ItemStack stack, @NotNull List<ItemStack> contents) {
        CompoundTag customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents));
        if (customData.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));
        }
    }
}
