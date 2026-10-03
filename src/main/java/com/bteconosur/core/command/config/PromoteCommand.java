package com.bteconosur.core.command.config;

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
import com.bteconosur.core.menu.config.PromoteMenu;
import com.bteconosur.core.tab.TabManager;
import com.bteconosur.core.util.DiscordLogger;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.PermissionManager;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.model.RangoUsuario;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.registry.RangoUsuarioRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

public class PromoteCommand extends BaseCommand {

    private final List<String> rangos = RangoUsuarioRegistry.getInstance().getRangosNames();

    public PromoteCommand() {
        super("promote", "<uuid/nombre_jugador> [rango]", "btecs.command.promote", CommandMode.BOTH);
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Player player = null;
        Language language = Language.getDefault();
        if (sender instanceof org.bukkit.entity.Player) {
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
            RangoUsuario rango = RangoUsuarioRegistry.getInstance().get(args[1]);
            if (rango == null) {
                PlayerLogger.error(sender, LanguageHandler.getText(language, "rango.not-found").replace("%search%", args[1]), (String) null);
                return true;
            }
            if ((targetPlayer.getRangoUsuario().equals(rango))) {
                String message = LanguageHandler.replaceMC("rango.already", language, targetPlayer);
                PlayerLogger.error(sender, PlaceholderUtils.replaceMC(message, language, rango), (String) null);
                return true;
            }

            PermissionManager.getInstance().switchRangoUsuario(targetPlayer, rango);
            PlayerLogger.info(targetPlayer, PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "rango.switch"), targetPlayer.getLanguage(), rango), ChatUtil.getDsRangoUsuarioSwitched(rango, targetPlayer.getLanguage()));
            String message = PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "rango.set"), targetPlayer.getLanguage(), rango);
            PlayerLogger.info(sender, PlaceholderUtils.replaceMC(message, language, targetPlayer), (String) null);

            String countryLog = LanguageHandler.getText(language, "rango.promote-staff-log");
            if (player == null) {
                countryLog = countryLog.replace("%player.nombre%", "CONSOLE").replace("%player.nombre.1%", "%player.nombre%");
                countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), targetPlayer);
            } else {
                countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), player, targetPlayer);
            }

            countryLog = PlaceholderUtils.replaceDS(countryLog, Language.getDefault(), rango);
            DiscordLogger.staffLog(countryLog);
            TabManager.getInstance().setTabLine(targetPlayer);
            return true;
        }

        if (player != null && args.length == 1) {
            String title = LanguageHandler.replaceMC("gui-titles.promote", language, targetPlayer);
            PromoteMenu menu = new PromoteMenu(player, title);
            menu.setBTECSPlayer(targetPlayer);
            menu.open();
        }
        return true;
    }

    @Override
    protected List<String> tabCompleteArgs(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            return PlayerRegistry.getInstance().getPlayerNames(args[0]);
        }
        if (args.length == 2) {
            return rangos.stream().filter(v -> v.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return Collections.emptyList();
    }
    
}
