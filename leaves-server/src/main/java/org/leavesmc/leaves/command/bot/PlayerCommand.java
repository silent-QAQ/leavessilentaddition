package org.leavesmc.leaves.command.bot;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.bot.ServerBot;
import org.leavesmc.leaves.command.ArgumentNode;
import org.leavesmc.leaves.command.CommandContext;
import org.leavesmc.leaves.command.LiteralNode;
import org.leavesmc.leaves.command.RootNode;
import org.leavesmc.leaves.command.arguments.BotArgumentType;
import org.leavesmc.leaves.entity.bot.action.MoveAction.MoveDirection;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.RED;

public final class PlayerCommand extends RootNode {
    public static final PlayerCommand INSTANCE = new PlayerCommand();

    private PlayerCommand() {
        super("player", BotCommandSupport.PERM_PLAYER);
        children(PlayerNameArgument::new);
    }

    private static final class PlayerNameArgument extends ArgumentNode<String> {
        private PlayerNameArgument() {
            super("name", StringArgumentType.word());
            children(
                SpawnNode::new,
                KillNode::new,
                SaveNode::new,
                ShadowNode::new,
                MoveNode::new,
                LookNode::new,
                JumpNode::new,
                SneakNode::new,
                UnsneakNode::new,
                SprintNode::new,
                UnsprintNode::new,
                AttackNode::new,
                UseNode::new,
                StopNode::new,
                DismountNode::new,
                OpenNode::new,
                IseeNode::new,
                EnderNode::new,
                HotbarNode::new,
                SwapHandsNode::new,
                DropNode::new,
                DropStackNode::new,
                DropAllNode::new,
                KeepINode::new,
                ReplenishNode::new,
                ReplenishChestNode::new
            );
        }
    }

    private abstract static class PlayerLiteralNode extends LiteralNode {
        protected PlayerLiteralNode(String name) {
            super(name);
        }

        protected @NotNull String targetName(@NotNull CommandContext context) {
            return context.getArgument(PlayerNameArgument.class);
        }

        protected @NotNull ServerBot targetBot(@NotNull CommandContext context) {
            return BotCommandSupport.requireBot(targetName(context));
        }
    }

    private static final class SpawnNode extends PlayerLiteralNode {
        private SpawnNode() {
            super("spawn");
            children(AtNode::new, InNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            CommandSender sender = context.getSender();
            String rawName = targetName(context);
            World world = BotCommandSupport.resolveWorld(sender, null, null);
            Location location = BotCommandSupport.resolveSpawnLocation(sender, world, null);
            if (location == null) {
                return false;
            }
            ServerBot bot = BotCommandSupport.createBot(sender, rawName, location, rawName);
            if (bot == null) {
                return false;
            }
            sender.sendMessage(text("Spawned fakeplayer " + bot.getScoreboardName(), GRAY));
            return true;
        }

        private static final class AtNode extends LiteralNode {
            private AtNode() {
                super("at");
                children(XNode::new);
            }
        }

        private static final class XNode extends ArgumentNode<Double> {
            private XNode() {
                super("x", DoubleArgumentType.doubleArg());
                children(YNode::new);
            }
        }

        private static final class YNode extends ArgumentNode<Double> {
            private YNode() {
                super("y", DoubleArgumentType.doubleArg());
                children(ZNode::new);
            }
        }

        private static final class ZNode extends ArgumentNode<Double> {
            private ZNode() {
                super("z", DoubleArgumentType.doubleArg());
                children(InNode::new);
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                return spawnAt(context, null);
            }
        }

        private static final class InNode extends LiteralNode {
            private InNode() {
                super("in");
                children(WorldNode::new);
            }
        }

        private static final class WorldNode extends ArgumentNode<World> {
            private WorldNode() {
                super("world", ArgumentTypes.world());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                return spawnAt(context, context.getArgument(WorldNode.class));
            }
        }

        private static boolean spawnAt(@NotNull CommandContext context, World explicitWorld) {
            CommandSender sender = context.getSender();
            String rawName = context.getArgument(PlayerNameArgument.class);
            Double x = context.getArgumentOrDefault("x", Double.class, null);
            Double y = context.getArgumentOrDefault("y", Double.class, null);
            Double z = context.getArgumentOrDefault("z", Double.class, null);
            Location explicitLocation = null;
            if (x != null && y != null && z != null) {
                World world = BotCommandSupport.resolveWorld(sender, explicitWorld, null);
                if (world == null) {
                    sender.sendMessage(text("Must specify world when executed by console", RED));
                    return false;
                }
                explicitLocation = new Location(world, x, y, z);
            }
            World world = BotCommandSupport.resolveWorld(sender, explicitWorld, explicitLocation);
            Location location = BotCommandSupport.resolveSpawnLocation(sender, world, explicitLocation);
            if (location == null) {
                return false;
            }
            if (explicitWorld != null) {
                location = BotCommandSupport.withWorld(explicitWorld, location);
            }
            ServerBot bot = BotCommandSupport.createBot(sender, rawName, location, rawName);
            if (bot == null) {
                return false;
            }
            sender.sendMessage(text("Spawned fakeplayer " + bot.getScoreboardName(), GRAY));
            return true;
        }
    }

    private static final class KillNode extends PlayerLiteralNode {
        private KillNode() {
            super("kill");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            return BotCommandSupport.removeBot(targetBot(context), context.getSender());
        }
    }

    private static final class SaveNode extends PlayerLiteralNode {
        private SaveNode() {
            super("save");
        }

        @Override
        public boolean requires(@NotNull CommandSourceStack source) {
            return source.getSender().hasPermission(BotCommandSupport.PERM_SAVE);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            return BotCommandSupport.saveBot(targetBot(context), context.getSender());
        }
    }

    private static final class ShadowNode extends PlayerLiteralNode {
        private ShadowNode() {
            super("shadow");
        }

        @Override
        public boolean requires(@NotNull CommandSourceStack source) {
            return source.getSender().hasPermission(BotCommandSupport.PERM_SHADOW);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            if (!(context.getSender() instanceof Player player)) {
                context.getSender().sendMessage(text("Only players can use shadow", RED));
                return false;
            }
            return BotCommandSupport.shadowPlayer(player);
        }
    }

    private static final class MoveNode extends PlayerLiteralNode {
        private MoveNode() {
            super("move");
            children(DirectionNode::new);
        }

        private static final class DirectionNode extends ArgumentNode<String> {
            private DirectionNode() {
                super("direction", StringArgumentType.word());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                String direction = context.getArgument(DirectionNode.class).toLowerCase();
                if ("stop".equals(direction)) {
                    BotCommandSupport.stopActionByName(bot, "move");
                    bot.setSprinting(false);
                    return true;
                }
                MoveDirection moveDirection = switch (direction) {
                    case "forward" -> MoveDirection.FORWARD;
                    case "backward" -> MoveDirection.BACKWARD;
                    case "left" -> MoveDirection.LEFT;
                    case "right" -> MoveDirection.RIGHT;
                    case "sprint" -> MoveDirection.FORWARD;
                    default -> null;
                };
                if (moveDirection == null) {
                    context.getSender().sendMessage(text("Unknown move direction: " + direction, RED));
                    return false;
                }
                BotCommandSupport.startMove(bot, moveDirection, "sprint".equals(direction));
                return true;
            }
        }
    }

    private static final class LookNode extends PlayerLiteralNode {
        private LookNode() {
            super("look");
            children(DirectionNode::new, AtNode::new);
        }

        private static final class DirectionNode extends ArgumentNode<String> {
            private DirectionNode() {
                super("direction", StringArgumentType.word());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                return BotCommandSupport.lookCardinal(
                    BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class)),
                    context.getArgument(DirectionNode.class)
                );
            }
        }

        private static final class AtNode extends LiteralNode {
            private AtNode() {
                super("at");
                children(XNode::new);
            }
        }

        private static final class XNode extends ArgumentNode<Double> {
            private XNode() {
                super("x", DoubleArgumentType.doubleArg());
                children(YNode::new);
            }
        }

        private static final class YNode extends ArgumentNode<Double> {
            private YNode() {
                super("y", DoubleArgumentType.doubleArg());
                children(ZNode::new);
            }
        }

        private static final class ZNode extends ArgumentNode<Double> {
            private ZNode() {
                super("z", DoubleArgumentType.doubleArg());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                ServerBot ignored = bot;
                org.leavesmc.leaves.bot.agent.actions.ServerLookAction action = new org.leavesmc.leaves.bot.agent.actions.ServerLookAction();
                action.setPos(new Vector(
                    context.getArgument("x", Double.class),
                    context.getArgument("y", Double.class),
                    context.getArgument("z", Double.class)
                ));
                return ignored.addBotAction(action, context.getSender());
            }
        }
    }

    private static final class JumpNode extends PlayerLiteralNode {
        private JumpNode() {
            super("jump");
            children(OnceNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.scheduleJump(targetBot(context), false);
            return true;
        }

        private static final class OnceNode extends LiteralNode {
            private OnceNode() {
                super("once");
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                BotCommandSupport.scheduleJump(BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class)), true);
                return true;
            }
        }
    }

    private static final class SneakNode extends PlayerLiteralNode {
        private SneakNode() {
            super("sneak");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.setSneaking(targetBot(context), true);
            return true;
        }
    }

    private static final class UnsneakNode extends PlayerLiteralNode {
        private UnsneakNode() {
            super("unsneak");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.setSneaking(targetBot(context), false);
            return true;
        }
    }

    private static final class SprintNode extends PlayerLiteralNode {
        private SprintNode() {
            super("sprint");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.setSprinting(targetBot(context), true);
            return true;
        }
    }

    private static final class UnsprintNode extends PlayerLiteralNode {
        private UnsprintNode() {
            super("unsprint");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.setSprinting(targetBot(context), false);
            return true;
        }
    }

    private static final class AttackNode extends PlayerLiteralNode {
        private AttackNode() {
            super("attack");
            children(ModeNode::new, IntervalNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.scheduleAttack(targetBot(context), 0, 1);
            return true;
        }

        private static final class ModeNode extends ArgumentNode<String> {
            private ModeNode() {
                super("mode", StringArgumentType.word());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                String mode = context.getArgument(ModeNode.class).toLowerCase();
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                return switch (mode) {
                    case "once" -> {
                        BotCommandSupport.scheduleAttack(bot, 0, 1);
                        yield true;
                    }
                    case "continuous" -> {
                        BotCommandSupport.scheduleAttack(bot, 1, -1);
                        yield true;
                    }
                    default -> {
                        context.getSender().sendMessage(text("Unknown attack mode: " + mode, RED));
                        yield false;
                    }
                };
            }
        }

        private static final class IntervalNode extends LiteralNode {
            private IntervalNode() {
                super("interval");
                children(TicksNode::new);
            }
        }

        private static final class TicksNode extends ArgumentNode<Integer> {
            private TicksNode() {
                super("ticks", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0));
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                BotCommandSupport.scheduleAttack(
                    BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class)),
                    context.getArgument(TicksNode.class),
                    -1
                );
                return true;
            }
        }
    }

    private static final class UseNode extends PlayerLiteralNode {
        private UseNode() {
            super("use");
            children(ModeNode::new, IntervalNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.scheduleUse(targetBot(context), 0, 1);
            return true;
        }

        private static final class ModeNode extends ArgumentNode<String> {
            private ModeNode() {
                super("mode", StringArgumentType.word());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                String mode = context.getArgument(ModeNode.class).toLowerCase();
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                return switch (mode) {
                    case "once" -> {
                        BotCommandSupport.scheduleUse(bot, 0, 1);
                        yield true;
                    }
                    case "continuous" -> {
                        BotCommandSupport.scheduleUse(bot, 1, -1);
                        yield true;
                    }
                    default -> {
                        context.getSender().sendMessage(text("Unknown use mode: " + mode, RED));
                        yield false;
                    }
                };
            }
        }

        private static final class IntervalNode extends LiteralNode {
            private IntervalNode() {
                super("interval");
                children(TicksNode::new);
            }
        }

        private static final class TicksNode extends ArgumentNode<Integer> {
            private TicksNode() {
                super("ticks", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0));
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                BotCommandSupport.scheduleUse(
                    BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class)),
                    context.getArgument(TicksNode.class),
                    -1
                );
                return true;
            }
        }
    }

    private static final class StopNode extends PlayerLiteralNode {
        private StopNode() {
            super("stop");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.stopAllActions(targetBot(context));
            return true;
        }
    }

    private static final class DismountNode extends PlayerLiteralNode {
        private DismountNode() {
            super("dismount");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            return BotCommandSupport.dismount(targetBot(context));
        }
    }

    private static class OpenNode extends PlayerLiteralNode {
        private OpenNode() {
            this("open");
        }

        protected OpenNode(String name) {
            super(name);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            if (!(context.getSender() instanceof Player player)) {
                context.getSender().sendMessage(text("Only players can open bot inventories", RED));
                return false;
            }
            return BotCommandSupport.openBotInventory(player, targetBot(context));
        }
    }

    private static final class IseeNode extends OpenNode {
        private IseeNode() {
            super("isee");
        }
    }

    private static final class EnderNode extends PlayerLiteralNode {
        private EnderNode() {
            super("ender");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            if (!(context.getSender() instanceof Player player)) {
                context.getSender().sendMessage(text("Only players can open bot ender chests", RED));
                return false;
            }
            return BotCommandSupport.openBotEnderChest(player, targetBot(context));
        }
    }

    private static final class HotbarNode extends PlayerLiteralNode {
        private HotbarNode() {
            super("hotbar");
            children(SlotNode::new);
        }

        private static final class SlotNode extends ArgumentNode<Integer> {
            private SlotNode() {
                super("slot", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 9));
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                BotCommandSupport.setHeldHotbarSlot(bot, context.getArgument(SlotNode.class) - 1);
                return true;
            }
        }
    }

    private static final class SwapHandsNode extends PlayerLiteralNode {
        private SwapHandsNode() {
            super("swaphands");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.swapHands(targetBot(context));
            return true;
        }
    }

    private static final class DropNode extends PlayerLiteralNode {
        private DropNode() {
            super("drop");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.dropMainHand(targetBot(context), false);
            return true;
        }
    }

    private static final class DropStackNode extends PlayerLiteralNode {
        private DropStackNode() {
            super("dropstack");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.dropMainHand(targetBot(context), true);
            return true;
        }
    }

    private static final class DropAllNode extends PlayerLiteralNode {
        private DropAllNode() {
            super("dropall");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            BotCommandSupport.dropAllItems(targetBot(context));
            return true;
        }
    }

    private static final class KeepINode extends PlayerLiteralNode {
        private KeepINode() {
            super("keepi");
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            ServerBot bot = targetBot(context);
            bot.setKeepInventoryOnDeath(!bot.isKeepInventoryOnDeath());
            context.getSender().sendMessage(text("keepi for " + bot.getScoreboardName() + " is now " + (bot.isKeepInventoryOnDeath() ? "on" : "off"), GRAY));
            return true;
        }
    }

    private static final class ReplenishNode extends PlayerLiteralNode {
        private ReplenishNode() {
            super("replenish");
            children(ValueNode::new);
        }

        private static final class ValueNode extends ArgumentNode<Boolean> {
            private ValueNode() {
                super("enabled", BoolArgumentType.bool());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                boolean enabled = context.getArgument(ValueNode.class);
                bot.setAutoReplenish(enabled);
                context.getSender().sendMessage(text("replenish for " + bot.getScoreboardName() + " is now " + (enabled ? "on" : "off"), GRAY));
                return true;
            }
        }
    }

    private static final class ReplenishChestNode extends PlayerLiteralNode {
        private ReplenishChestNode() {
            super("replenishchest");
            children(ValueNode::new);
        }

        private static final class ValueNode extends ArgumentNode<Boolean> {
            private ValueNode() {
                super("enabled", BoolArgumentType.bool());
            }

            @Override
            protected boolean execute(@NotNull CommandContext context) {
                ServerBot bot = BotCommandSupport.requireBot(context.getArgument(PlayerNameArgument.class));
                boolean enabled = context.getArgument(ValueNode.class);
                bot.setAutoReplenishFromChest(enabled);
                context.getSender().sendMessage(text("replenishchest for " + bot.getScoreboardName() + " is now " + (enabled ? "on" : "off"), GRAY));
                return true;
            }
        }
    }
}
