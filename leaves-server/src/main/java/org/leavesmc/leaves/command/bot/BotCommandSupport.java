package org.leavesmc.leaves.command.bot;

import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.world.InteractionHand;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.LeavesConfig;
import org.leavesmc.leaves.bot.BotInventoryGui;
import org.leavesmc.leaves.bot.BotCreateState;
import org.leavesmc.leaves.bot.BotList;
import org.leavesmc.leaves.bot.BotUtil;
import org.leavesmc.leaves.bot.ServerBot;
import org.leavesmc.leaves.bot.agent.actions.ServerAttackAction;
import org.leavesmc.leaves.bot.agent.actions.ServerBreakBlockAction;
import org.leavesmc.leaves.bot.agent.actions.ServerJumpAction;
import org.leavesmc.leaves.bot.agent.actions.ServerLookAction;
import org.leavesmc.leaves.bot.agent.actions.ServerMoveAction;
import org.leavesmc.leaves.bot.agent.actions.ServerSneakAction;
import org.leavesmc.leaves.bot.agent.actions.ServerUseItemAction;
import org.leavesmc.leaves.bot.agent.actions.ServerUseItemAutoAction;
import org.leavesmc.leaves.entity.bot.action.MoveAction.MoveDirection;
import org.leavesmc.leaves.event.bot.BotCreateEvent;
import org.leavesmc.leaves.event.bot.BotRemoveEvent;

import java.util.Locale;

import static net.kyori.adventure.text.Component.text;

public final class BotCommandSupport {

    public static final String PERM_PLAYER = "bukkit.command.player";
    public static final String PERM_TPB = "bot.tpb";
    public static final String PERM_SHADOW = "bot.shadow";
    public static final String PERM_SAVE = "bot.save";

    private BotCommandSupport() {
    }

    public static @Nullable ServerBot findBot(@NotNull String name) {
        String fullName = BotUtil.getFullName(name);
        ServerBot bot = BotList.INSTANCE.getBotByName(fullName);
        if (bot != null) {
            return bot;
        }
        return BotList.INSTANCE.getBotByName(name);
    }

    public static @Nullable ServerBot createBot(
        @NotNull CommandSender sender,
        @NotNull String rawName,
        @NotNull Location location,
        @Nullable String skinName
    ) {
        String fullName = BotUtil.getFullName(rawName);
        if (!isCreateLegal(sender, fullName)) {
            return null;
        }
        String resolvedSkin = skinName == null ? rawName : skinName;
        return BotCreateState.builder(rawName, location)
            .createReason(BotCreateEvent.CreateReason.COMMAND)
            .skinName(resolvedSkin)
            .creator(sender)
            .build()
            .createNow();
    }

    public static boolean isCreateLegal(@NotNull CommandSender sender, @NotNull String fullName) {
        return isCreateLegal(sender, fullName, null);
    }

    public static boolean isCreateLegal(@NotNull CommandSender sender, @NotNull String fullName, @Nullable Player ignoredPlayer) {
        if (!fullName.matches("^[a-zA-Z0-9_]{4,16}$")) {
            sender.sendMessage(text("This name is illegal, bot name must be 4-16 characters and contain only letters, numbers, and underscores.", NamedTextColor.RED));
            return false;
        }
        Player onlinePlayer = Bukkit.getPlayerExact(fullName);
        if ((onlinePlayer != null && (ignoredPlayer == null || !onlinePlayer.getUniqueId().equals(ignoredPlayer.getUniqueId())))
            || BotList.INSTANCE.getBotByName(fullName) != null) {
            sender.sendMessage(text("This bot is already in server", NamedTextColor.RED));
            return false;
        }
        if (LeavesConfig.modify.fakeplayer.unableNames.contains(fullName)) {
            sender.sendMessage(text("This name is not allowed in this server", NamedTextColor.RED));
            return false;
        }
        if (BotList.INSTANCE.bots.size() >= LeavesConfig.modify.fakeplayer.limit) {
            sender.sendMessage(text("Bot number limit exceeded", NamedTextColor.RED));
            return false;
        }
        return true;
    }

    public static boolean removeBot(@NotNull ServerBot bot, @Nullable CommandSender sender) {
        boolean success = BotList.INSTANCE.removeBot(bot, BotRemoveEvent.RemoveReason.COMMAND, sender, false, false);
        if (!success && sender != null) {
            sender.sendMessage(text("Bot remove canceled by a plugin", NamedTextColor.RED));
        }
        return success;
    }

    public static boolean saveBot(@NotNull ServerBot bot, @NotNull CommandSender sender) {
        if (!LeavesConfig.modify.fakeplayer.canManualSaveAndLoad) {
            sender.sendMessage(text("Manual bot save is disabled in Leaves config", NamedTextColor.RED));
            return false;
        }
        boolean success = BotList.INSTANCE.removeBot(bot, BotRemoveEvent.RemoveReason.COMMAND, sender, true, false);
        if (!success) {
            sender.sendMessage(text("Bot save canceled by a plugin", NamedTextColor.RED));
        }
        return success;
    }

    public static boolean teleportBot(@NotNull ServerBot bot, @NotNull Location location) {
        return bot.getBukkitEntity().teleport(location, org.bukkit.event.player.PlayerTeleportEvent.TeleportCause.COMMAND);
    }

    public static boolean openBotInventory(@NotNull Player viewer, @NotNull ServerBot bot) {
        if (!LeavesConfig.modify.fakeplayer.canOpenInventory) {
            viewer.sendMessage(text("Fakeplayer inventory GUI is disabled in Leaves config", NamedTextColor.RED));
            return false;
        }
        BotInventoryGui.INSTANCE.openInventory(viewer, bot);
        return true;
    }

    public static boolean lookCardinal(@NotNull ServerBot bot, @NotNull String direction) {
        Vector vector = switch (direction.toLowerCase(Locale.ROOT)) {
            case "north" -> new Vector(0, 0, -1);
            case "south" -> new Vector(0, 0, 1);
            case "east" -> new Vector(1, 0, 0);
            case "west" -> new Vector(-1, 0, 0);
            case "up" -> new Vector(0, 1, 0);
            case "down" -> new Vector(0, -1, 0);
            default -> null;
        };
        if (vector == null) {
            return false;
        }
        ServerLookAction action = new ServerLookAction();
        action.setPos(bot.getLocation().toVector().add(vector));
        return bot.addBotAction(action, null);
    }

    public static void startMove(@NotNull ServerBot bot, @NotNull MoveDirection direction, boolean sprint) {
        stopActionByName(bot, "move");
        ServerMoveAction moveAction = new ServerMoveAction();
        moveAction.setDirection(direction);
        bot.addBotAction(moveAction, null);
        bot.setSprinting(sprint);
    }

    public static void stopActionByName(@NotNull ServerBot bot, @NotNull String actionName) {
        bot.getBotActions().removeIf(action -> {
            if (action.getName().equals(actionName)) {
                action.stop(bot, org.leavesmc.leaves.event.bot.BotActionStopEvent.Reason.COMMAND);
                return true;
            }
            return false;
        });
    }

    public static void stopAllActions(@NotNull ServerBot bot) {
        bot.getBotActions().forEach(action -> action.stop(bot, org.leavesmc.leaves.event.bot.BotActionStopEvent.Reason.COMMAND));
        bot.getBotActions().clear();
        bot.setSprinting(false);
    }

    public static void scheduleJump(@NotNull ServerBot bot, boolean once) {
        ServerJumpAction action = new ServerJumpAction();
        if (once) {
            action.setDoNumber(1);
            action.setDoIntervalTick(0);
        } else {
            action.setDoNumber(-1);
            action.setDoIntervalTick(1);
        }
        bot.addBotAction(action, null);
    }

    public static void setSneaking(@NotNull ServerBot bot, boolean sneak) {
        stopActionByName(bot, "sneak");
        if (sneak) {
            bot.addBotAction(new ServerSneakAction(), null);
        } else {
            bot.setShiftKeyDown(false);
        }
    }

    public static void setSprinting(@NotNull ServerBot bot, boolean sprint) {
        bot.setSprinting(sprint);
    }

    public static void scheduleAttack(@NotNull ServerBot bot, int interval, int times) {
        stopActionByName(bot, "attack");
        stopActionByName(bot, "break");
        var action = new ServerAttackOrBreakAction();
        action.setDoIntervalTick(interval);
        action.setDoNumber(times);
        bot.addBotAction(action, null);
    }

    public static void scheduleUse(@NotNull ServerBot bot, int interval, int times) {
        stopActionByName(bot, "use");
        stopActionByName(bot, "use_auto");
        ServerUseItemAutoAction action = new ServerUseItemAutoAction();
        action.setDoIntervalTick(interval);
        action.setDoNumber(times);
        bot.addBotAction(action, null);
    }

    public static boolean dismount(@NotNull ServerBot bot) {
        if (bot.isPassenger()) {
            bot.removeVehicle();
            return true;
        }
        return false;
    }

    public static @Nullable Location resolveSpawnLocation(@NotNull CommandSender sender, @Nullable World world, @Nullable Location fallbackLocation) {
        if (fallbackLocation != null) {
            return fallbackLocation;
        }
        if (sender instanceof org.bukkit.entity.Entity entity) {
            return entity.getLocation();
        }
        if (world != null) {
            return world.getSpawnLocation();
        }
        sender.sendMessage(text("Must specify world and location when executed by console", NamedTextColor.RED));
        return null;
    }

    public static @Nullable World resolveWorld(@NotNull CommandSender sender, @Nullable World explicitWorld, @Nullable Location explicitLocation) {
        if (explicitWorld != null) {
            return explicitWorld;
        }
        if (explicitLocation != null && explicitLocation.getWorld() != null) {
            return explicitLocation.getWorld();
        }
        if (sender instanceof org.bukkit.entity.Entity entity) {
            return entity.getWorld();
        }
        return null;
    }

    public static @Nullable Location withWorld(@NotNull World world, @NotNull Location location) {
        return new Location(world, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
    }

    public static @Nullable World getWorldByName(@NotNull String name) {
        return Bukkit.getWorld(name);
    }

    public static boolean shadowPlayer(@NotNull Player player) {
        if (!isCreateLegal(player, player.getName(), player)) {
            return false;
        }
        Location location = player.getLocation();
        ItemStack[] storageContents = cloneItems(player.getInventory().getStorageContents());
        ItemStack[] armorContents = cloneItems(player.getInventory().getArmorContents());
        ItemStack[] extraContents = cloneItems(player.getInventory().getExtraContents());
        ItemStack[] enderContents = cloneItems(player.getEnderChest().getContents());
        int heldSlot = player.getInventory().getHeldItemSlot();
        double health = player.getHealth();
        int foodLevel = player.getFoodLevel();
        float saturation = player.getSaturation();
        float exhaustion = player.getExhaustion();
        boolean sprinting = player.isSprinting();
        boolean sneaking = player.isSneaking();
        World world = location.getWorld();

        player.kick(text("You have been shadowed by a fakeplayer", NamedTextColor.YELLOW));
        if (world == null) {
            return false;
        }

        ServerBot bot = createBot(player, player.getName(), new Location(world, location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch()), player.getName());
        if (bot == null) {
            return false;
        }

        Player bukkitBot = bot.getBukkitEntity();
        bukkitBot.getInventory().setStorageContents(storageContents);
        bukkitBot.getInventory().setArmorContents(armorContents);
        bukkitBot.getInventory().setExtraContents(extraContents);
        bukkitBot.getInventory().setHeldItemSlot(heldSlot);
        bukkitBot.getEnderChest().setContents(enderContents);
        bukkitBot.setHealth(Math.min(health, bukkitBot.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()));
        bukkitBot.setFoodLevel(foodLevel);
        bukkitBot.setSaturation(saturation);
        bukkitBot.setExhaustion(exhaustion);
        bukkitBot.teleport(location, PlayerTeleportEvent.TeleportCause.PLUGIN);
        bot.setSprinting(sprinting);
        bot.setShiftKeyDown(sneaking);
        return true;
    }

    public static void swapHands(@NotNull ServerBot bot) {
        net.minecraft.world.item.ItemStack main = bot.getItemInHand(InteractionHand.MAIN_HAND).copy();
        net.minecraft.world.item.ItemStack off = bot.getItemInHand(InteractionHand.OFF_HAND).copy();
        bot.setItemInHand(InteractionHand.MAIN_HAND, off);
        bot.setItemInHand(InteractionHand.OFF_HAND, main);
        bot.updateItemInHand(InteractionHand.MAIN_HAND);
        bot.updateItemInHand(InteractionHand.OFF_HAND);
    }

    public static @NotNull ServerBot requireBot(@NotNull String name) throws IllegalArgumentException {
        ServerBot bot = findBot(name);
        if (bot == null) {
            throw new IllegalArgumentException("Bot not found: " + name);
        }
        return bot;
    }

    public static @NotNull org.bukkit.Location botLocationIn(@NotNull ServerBot bot, @NotNull World world) {
        org.bukkit.Location current = bot.getBukkitEntity().getLocation();
        return new org.bukkit.Location(world, current.getX(), current.getY(), current.getZ(), current.getYaw(), current.getPitch());
    }

    public static void setHeldHotbarSlot(@NotNull ServerBot bot, int slot) {
        if (slot < 0 || slot > 8) {
            throw new IllegalArgumentException("Hotbar slot must be between 0 and 8");
        }
        bot.getBukkitEntity().getInventory().setHeldItemSlot(slot);
        bot.updateItemInHand(InteractionHand.MAIN_HAND);
    }

    public static void dropMainHand(@NotNull ServerBot bot, boolean entireStack) {
        bot.drop(entireStack);
        bot.updateItemInHand(InteractionHand.MAIN_HAND);
    }

    public static void dropAllItems(@NotNull ServerBot bot) {
        bot.dropAll(false);
    }

    public static boolean openBotEnderChest(@NotNull Player viewer, @NotNull ServerBot bot) {
        viewer.openInventory(bot.getBukkitEntity().getEnderChest());
        return true;
    }

    private static void copyPlayerInventory(@NotNull Player player, @NotNull Player bot) {
        bot.getInventory().setStorageContents(player.getInventory().getStorageContents());
        bot.getInventory().setArmorContents(player.getInventory().getArmorContents());
        bot.getInventory().setExtraContents(player.getInventory().getExtraContents());
        bot.getInventory().setHeldItemSlot(player.getInventory().getHeldItemSlot());
    }

    private static void copyEnderChest(@NotNull Player player, @NotNull Player bot) {
        ItemStack[] contents = player.getEnderChest().getContents();
        ItemStack[] cloned = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            cloned[i] = contents[i] == null ? null : contents[i].clone();
        }
        bot.getEnderChest().setContents(cloned);
    }

    private static ItemStack[] cloneItems(ItemStack[] contents) {
        ItemStack[] cloned = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            cloned[i] = contents[i] == null ? null : contents[i].clone();
        }
        return cloned;
    }

    private static final class ServerAttackOrBreakAction extends ServerAttackAction {
        private final ServerBreakBlockAction breakAction = new ServerBreakBlockAction();

        @Override
        public boolean doTick(@NotNull ServerBot bot) {
            if (super.doTick(bot)) {
                return true;
            }
            return this.breakAction.doTick(bot);
        }
    }
}
