package net.tfminecraft.research.command;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import net.tfminecraft.research.Research;
import net.tfminecraft.research.Texts;
import net.tfminecraft.tlibs.feedback.Arg;

public final class CommandManager implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("research.admin")) {
            Texts.send(sender, "command.no_permission");
            return true;
        }

        if (args.length == 0) {
            Texts.send(sender, "command.usage");
            return true;
        }

        if ("reload".equalsIgnoreCase(args[0])) {
            reload(sender);
            return true;
        }

        Texts.send(sender, "command.unknown_subcommand");
        return true;
    }

    private static void reload(CommandSender sender) {
        if (Research.plugin.reloadAll()) {
            Texts.send(sender, "reload.success");
        } else {
            Texts.sendProblem(sender, "reload.failed");
        }
        List<String> problems = Texts.problems();
        if (problems.isEmpty()) {
            return;
        }
        Texts.sendProblem(sender, "reload.problems", Arg.text("count", problems.size()));
        for (String problem : problems) {
            Texts.sendProblem(sender, "reload.problem", Arg.text("problem", problem));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("research.admin")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(sub -> sub.startsWith(prefix)).toList();
        }
        return Collections.emptyList();
    }
}
