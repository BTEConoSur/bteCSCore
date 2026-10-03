package com.bteconosur.core.command.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.config.LanguageSelectMenu;
import com.bteconosur.core.util.ConfigurationService;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PlayerRegistry;

public class LanguageSetCommand extends BaseCommand {

    public LanguageSetCommand() {
        super("set", "<nombre_jugador> [idioma]", "btecs.command.language.set", CommandMode.BOTH);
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
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand().replace(" " + command, ""));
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
            Language targetLang = Language.getByCode(args[1]);
            if (targetLang == null) {
                String message = LanguageHandler.getText(language, "language.not-found").replace("%search%", args[1]);
                PlayerLogger.error(sender, message, (String) null);
                return true;
            }

            if (targetPlayer.getLanguage().equals(targetLang)) {
                String message = LanguageHandler.replaceMC( "language.already", language, targetPlayer).replace("%language%", targetLang.getDisplayMCName(language));
                PlayerLogger.info(sender, message, (String) null);
                return true;
            }

            targetPlayer = ConfigurationService.setLang(targetPlayer, targetLang);
            PlayerLogger.info(targetPlayer, LanguageHandler.getText(targetLang, "language.switch").replace("%language%", targetLang.getDisplayMCName(targetLang)), (String) null);
            PlayerLogger.info(sender, LanguageHandler.replaceMC("language.set", language, targetPlayer).replace("%language%", targetLang.getDisplayMCName(language)), (String) null);
            return true;
        }

        if (player != null && args.length == 1) {
            String title = LanguageHandler.replaceMC("gui-titles.language-set", language, targetPlayer);
            LanguageSelectMenu menu = new LanguageSelectMenu(player, title);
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
            List<String> idiomas = new ArrayList<>();
            idiomas.add(Language.ENGLISH.getCode());
            idiomas.add(Language.SPANISH.getCode());
            idiomas.add(Language.SPANISH_ARGENTINA.getCode());
            return idiomas.stream().filter(v -> v.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return Collections.emptyList();
    }

}
