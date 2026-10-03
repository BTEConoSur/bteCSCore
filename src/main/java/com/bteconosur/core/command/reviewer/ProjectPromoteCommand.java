package com.bteconosur.core.command.reviewer;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.command.GenericHelpCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.project.ProjectPromoteMenu;
import com.bteconosur.core.tab.TabManager;
import com.bteconosur.core.util.DiscordLogger;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.PermissionManager;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.model.TipoUsuario;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.registry.TipoUsuarioRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

public class ProjectPromoteCommand extends BaseCommand {

    private final List<String> tipos = TipoUsuarioRegistry.getInstance().getTiposNames();

    public ProjectPromoteCommand() {
        super("promote", "<nombre>|<uuid> [tipo]", "btecs.command.reviewer", CommandMode.BOTH);
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Player player = null;
        Language language = Language.getDefault();
        boolean isPlayerCommand = sender instanceof org.bukkit.entity.Player;
        if (isPlayerCommand) {
            player = PlayerRegistry.getInstance().get(sender);
            language = player.getLanguage();
        }
        if ((player != null && (args.length < 1 || args.length > 2)) || (player == null && args.length != 2)) {
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand());
            PlayerLogger.info(sender, message, (String) null);
            return true;
        }

        UUID uuid;
        Player targetPlayer;
        PlayerRegistry playerRegistry = PlayerRegistry.getInstance();

        if (isPlayerCommand && !PermissionManager.getInstance().isReviewer(player)) {
            PlayerLogger.error(player, LanguageHandler.getText(language, "reviewer.not-a-reviewer-country"), (String) null);
            return true;
        }

        try{
            uuid = UUID.fromString(args[0]);
            targetPlayer = playerRegistry.get(uuid);
        } catch (IllegalArgumentException exception){
            targetPlayer = playerRegistry.findByName(args[0]);
        }

        if (targetPlayer == null) {
            String message = LanguageHandler.getText(language, "player-not-registered").replace("%player%", args[0]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        if (args.length == 2) {
            TipoUsuario tipo = TipoUsuarioRegistry.getInstance().get(args[1]);
            if (tipo == null) {
                PlayerLogger.error(sender, LanguageHandler.getText(language, "tipo.not-found").replace("%search%", args[1]), (String) null);
                return true;
            }
            if ((targetPlayer.getTipoUsuario().equals(tipo))) {
                String message = LanguageHandler.replaceMC("tipo.already", language, targetPlayer);
                PlayerLogger.error(sender, PlaceholderUtils.replaceMC(message, language, tipo), (String) null);
                return true;
            }

            PermissionManager.getInstance().switchTipoUsuario(targetPlayer, tipo);
            PlayerLogger.info(targetPlayer, PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "tipo.switch"), targetPlayer.getLanguage(), tipo), ChatUtil.getDsTipoUsuarioSwitched(tipo, targetPlayer.getLanguage()));
            String message = PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "tipo.set"), targetPlayer.getLanguage(), tipo);
            PlayerLogger.info(sender, PlaceholderUtils.replaceMC(message, language, targetPlayer), (String) null);
            
            String countryLog = LanguageHandler.getText(language, "tipo.promote-staff-log");
            if (player == null) {
                countryLog = countryLog.replace("%player.nombre%", "CONSOLE").replace("%player.nombre.1%", "%player.nombre%");
                countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), targetPlayer);
            } else {
                countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), player, targetPlayer);
            }

            countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), tipo);
            DiscordLogger.staffLog(countryLog);
            TabManager.getInstance().setTabLine(targetPlayer);
            return true;
        }

        if (player != null && args.length == 1) {
            String title = LanguageHandler.replaceMC("gui-titles.project-promote", language, targetPlayer);
            ProjectPromoteMenu menu = new ProjectPromoteMenu(player, title);
            menu.setBTECSPlayer(targetPlayer);
            menu.open();
        }
        return true;
    }

    @Override
    protected boolean customPermissionCheck(CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player player)) return true;
        Player commandPlayer = PlayerRegistry.getInstance().get(((org.bukkit.entity.Player) sender).getUniqueId());
        return PermissionManager.getInstance().isReviewer(commandPlayer);
    }

    @Override
    protected List<String> tabCompleteArgs(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return PlayerRegistry.getInstance().getPlayerNames(args[0]);
        }
        if (args.length == 2) {
            return tipos.stream().filter(v -> v.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return Collections.emptyList();
    }
}
