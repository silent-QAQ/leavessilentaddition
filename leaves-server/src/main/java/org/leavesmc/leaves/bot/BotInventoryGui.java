package org.leavesmc.leaves.bot;

import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event.Result;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryView;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.command.bot.BotCommandSupport;
import org.leavesmc.leaves.entity.bot.CraftBot;
import org.leavesmc.leaves.event.bot.BotInventoryOpenEvent;
import org.leavesmc.leaves.plugin.MinecraftInternalPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BotInventoryGui implements Listener {

    public static final BotInventoryGui INSTANCE = new BotInventoryGui();

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private volatile boolean registered = false;

    private BotInventoryGui() {
    }

    public void init() {
        if (this.registered) {
            return;
        }
        Bukkit.getPluginManager().registerEvents(this, MinecraftInternalPlugin.INSTANCE);
        this.registered = true;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBotInventoryOpen(@NotNull BotInventoryOpenEvent event) {
        Player viewer = event.getOpenPlayer();
        if (viewer == null) {
            return;
        }
        if (!(event.getBot() instanceof CraftBot craftBot)) {
            return;
        }
        this.sessions.put(viewer.getUniqueId(), new Session(craftBot.getHandle()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = false)
    public void onInventoryClick(@NotNull InventoryClickEvent event) {
        HumanEntity clicker = event.getWhoClicked();
        Session session = this.sessions.get(clicker.getUniqueId());
        if (session == null) {
            return;
        }

        InventoryView view = event.getView();
        if (!(view.getTopInventory() instanceof org.bukkit.craftbukkit.inventory.CraftInventory craftInventory)) {
            return;
        }
        if (!(craftInventory.getInventory() instanceof BotInventoryContainer container)) {
            return;
        }
        if (container.getViewer().getUniqueId() != clicker.getUniqueId()) {
            return;
        }

        int rawSlot = event.getRawSlot();
        if (rawSlot < 0 || rawSlot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        if (!container.isControlSlot(rawSlot)) {
            return;
        }

        event.setCancelled(true);
        event.setResult(Result.DENY);

        if (!(clicker instanceof Player player)) {
            return;
        }

        switch (rawSlot) {
            case 0 -> dispatch(player, "player " + session.botName + " stop");
            case 5 -> dispatch(player, "player " + session.botName + " swaphands");
            case 6 -> dispatchDrop(player, session.botName, event.getClick());
            case 8 -> {
                container.toggleRowMode();
                player.updateInventory();
            }
            case 9, 10, 11, 12, 13, 14, 15, 16, 17 -> handleSecondRow(player, session.botName, container, rawSlot, event.getClick());
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(@NotNull InventoryCloseEvent event) {
        this.clearSession(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(@NotNull PlayerQuitEvent event) {
        this.clearSession(event.getPlayer().getUniqueId());
    }

    public void openInventory(@NotNull Player viewer, @NotNull ServerBot bot) {
        this.sessions.put(viewer.getUniqueId(), new Session(bot));
        bot.openInventoryFor(viewer);
    }

    private void handleSecondRow(@NotNull Player player, @NotNull String botName, @NotNull BotInventoryContainer container, int rawSlot, @NotNull ClickType clickType) {
        if (container.getRowMode() == BotInventoryContainer.RowMode.HOTBAR) {
            int hotbarIndex = rawSlot - 9;
            dispatch(player, "player " + botName + " hotbar " + (hotbarIndex + 1));
            player.updateInventory();
            return;
        }

        switch (rawSlot) {
            case 9 -> dispatch(player, clickType.isLeftClick() && !isDoubleClick(clickType)
                ? "player " + botName + " attack once"
                : "player " + botName + " attack continuous");
            case 10 -> dispatch(player, isDoubleClick(clickType)
                ? "player " + botName + " attack interval 10"
                : "player " + botName + " attack interval 12");
            case 11 -> dispatch(player, clickType.isLeftClick() && !isDoubleClick(clickType)
                ? "player " + botName + " use once"
                : "player " + botName + " use continuous");
            case 12 -> dispatch(player, isDoubleClick(clickType)
                ? "player " + botName + " jump"
                : "player " + botName + " jump once");
            case 13 -> dispatch(player, playerToggleSneakCommand(botName));
            case 14 -> dispatch(player, "player " + botName + " look at " + fmt(player.getLocation().getX()) + " " + fmt(player.getLocation().getY()) + " " + fmt(player.getLocation().getZ()));
            case 15 -> dispatch(player, "player " + botName + " dismount");
            case 16 -> {
                if (isDoubleClick(clickType)) {
                    dispatch(player, "player " + botName + " sprint");
                } else {
                    dispatch(player, "player " + botName + " unsprint");
                }
                dispatch(player, "player " + botName + " move forward");
            }
            case 17 -> dispatch(player, "player " + botName + " ender");
            default -> {
            }
        }
    }

    private void dispatchDrop(@NotNull Player player, @NotNull String botName, @NotNull ClickType clickType) {
        if (clickType.isShiftClick()) {
            dispatch(player, "player " + botName + " dropall");
        } else if (isDoubleClick(clickType)) {
            dispatch(player, "player " + botName + " dropstack");
        } else {
            dispatch(player, "player " + botName + " drop");
        }
    }

    private @NotNull String playerToggleSneakCommand(@NotNull String botName) {
        ServerBot bot = BotCommandSupport.requireBot(botName);
        return "player " + botName + " " + (bot.isShiftKeyDown() ? "unsneak" : "sneak");
    }

    private void dispatch(@NotNull Player player, @NotNull String command) {
        Bukkit.dispatchCommand(player, command);
    }

    private void clearSession(@NotNull UUID viewerId) {
        this.sessions.remove(viewerId);
    }

    private static @NotNull String fmt(double value) {
        return Double.toString(Math.round(value * 100.0D) / 100.0D);
    }

    private static boolean isDoubleClick(@NotNull ClickType clickType) {
        return clickType == ClickType.DOUBLE_CLICK;
    }

    private record Session(String botName) {
        private Session(@NotNull ServerBot bot) {
            this(bot.getScoreboardName());
        }
    }
}
