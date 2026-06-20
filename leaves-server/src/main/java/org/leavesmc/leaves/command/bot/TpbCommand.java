package org.leavesmc.leaves.command.bot;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.bot.ServerBot;
import org.leavesmc.leaves.command.ArgumentNode;
import org.leavesmc.leaves.command.CommandContext;
import org.leavesmc.leaves.command.RootNode;

import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.RED;

public final class TpbCommand extends RootNode {
    public static final TpbCommand INSTANCE = new TpbCommand();

    private TpbCommand() {
        super("tpb", BotCommandSupport.PERM_TPB);
        children(BotNameArgument::new);
    }

    private static final class BotNameArgument extends ArgumentNode<String> {
        private BotNameArgument() {
            super("name", StringArgumentType.word());
            children(TargetPlayerArgument::new, XNode::new);
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) {
            if (!(context.getSender() instanceof Player player)) {
                context.getSender().sendMessage(text("Only players can teleport to a bot without a target", RED));
                return false;
            }
            ServerBot bot = BotCommandSupport.requireBot(context.getArgument(BotNameArgument.class));
            return player.teleport(bot.getBukkitEntity().getLocation());
        }
    }

    private static final class TargetPlayerArgument extends ArgumentNode<PlayerSelectorArgumentResolver> {
        private TargetPlayerArgument() {
            super("target", ArgumentTypes.player());
        }

        @Override
        protected boolean execute(@NotNull CommandContext context) throws CommandSyntaxException {
            Player target = context.getArgument(TargetPlayerArgument.class).resolve(context.getSource()).getFirst();
            ServerBot bot = BotCommandSupport.requireBot(context.getArgument(BotNameArgument.class));
            return BotCommandSupport.teleportBot(bot, target.getLocation());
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
            ServerBot bot = BotCommandSupport.requireBot(context.getArgument(BotNameArgument.class));
            Location base = bot.getBukkitEntity().getLocation();
            Location location = new Location(
                base.getWorld(),
                context.getArgument("x", Double.class),
                context.getArgument("y", Double.class),
                context.getArgument("z", Double.class),
                base.getYaw(),
                base.getPitch()
            );
            return BotCommandSupport.teleportBot(bot, location);
        }
    }

    @Override
    public boolean requires(@NotNull CommandSourceStack source) {
        return source.getSender().hasPermission(BotCommandSupport.PERM_TPB);
    }
}
