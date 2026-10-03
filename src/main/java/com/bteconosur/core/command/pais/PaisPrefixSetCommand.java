package com.bteconosur.core.command.pais;

import java.util.Collections;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.config.PaisPrefixSelectMenu;
import com.bteconosur.core.tab.TabManager;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

public class PaisPrefixSetCommand extends BaseCommand {

    private final List<String> paises = PaisRegistry.getInstance().getPaisesNamesWithouthAnt();

    public PaisPrefixSetCommand() {
        super("set", "<nombre_jugador> [pais]", "btecs.command.prefix.set", CommandMode.BOTH);
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Player player = null;
        Language language = Language.getDefault();
        PlayerRegistry pr = PlayerRegistry.getInstance();
        if (sender instanceof org.bukkit.entity.Player) {
            player = pr.get(sender);
            language = player.getLanguage();
        }

        if ((player != null && (args.length < 1 || args.length > 2)) || (player == null && args.length != 2)) {
            String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand().replace(" " + command, ""));
            PlayerLogger.info(sender, message, (String) null);
            return true;
        }
        
        Player targetPlayer = pr.findByName(args[0]);
        if (targetPlayer == null) {
            String message = LanguageHandler.getText(language, "player-not-found").replace("%player%", args[0]);
            PlayerLogger.error(sender, message, (String) null);
            return true;
        }

        if (args.length == 2) {
            Pais pais;
            if (args[1].equalsIgnoreCase(LanguageHandler.getText(language, "placeholder.tour.international").toLowerCase())) {
                pais = null;
            } else {
                pais = PaisRegistry.getInstance().get(args[1]);
                if (pais == null) {
                    PlayerLogger.error(sender, LanguageHandler.getText(language, "pais-not-found").replace("%search%", args[1]), (String) null);
                    return true;
                }
            }

            if ((targetPlayer.getPaisPrefix() != null && targetPlayer.getPaisPrefix().equals(pais) || (targetPlayer.getPaisPrefix() == null && pais == null))) {
                PlayerLogger.error(sender, LanguageHandler.replaceMC("country-prefix.already", language, targetPlayer), (String) null);
                return true;
            }

            targetPlayer.setPaisPrefix(pais);
            targetPlayer = pr.merge(targetPlayer.getUuid());
            PlayerLogger.info(targetPlayer, PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "country-prefix.switched"), targetPlayer.getLanguage(), targetPlayer), (String) null);
            PlayerLogger.info(sender, PlaceholderUtils.replaceMC(LanguageHandler.getText(language, "country-prefix.set"), language, targetPlayer), (String) null);
            TabManager.getInstance().setTabLine(targetPlayer);
            return true;
        }

        if (player != null && args.length == 1) {
            String title = LanguageHandler.replaceMC("gui-titles.pais-prefix-set", language, targetPlayer);
            PaisPrefixSelectMenu menu = new PaisPrefixSelectMenu(player, title);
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
            Language language = Language.getDefault();
            if (sender instanceof org.bukkit.entity.Player) language = PlayerRegistry.getInstance().get(sender).getLanguage();
            paises.add(LanguageHandler.getText(language, "placeholder.tour.international").toLowerCase());
            return paises.stream().filter(v -> v.toLowerCase().startsWith(args[1].toLowerCase())).toList();
        }
        return Collections.emptyList();
    }

}
