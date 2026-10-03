package com.bteconosur.core.command.pais;

import org.bukkit.command.CommandSender;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.command.GenericHelpCommand;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.menu.config.PaisPrefixSelectMenu;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PlayerRegistry;

public class PaisPrefixCommand extends BaseCommand {

    public PaisPrefixCommand() {
        super("pais", "", "btecs.command.pais", CommandMode.BOTH);
        this.addSubcommand(new PaisPrefixSetCommand());
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof org.bukkit.entity.Player)) {
            PlayerLogger.info(sender, LanguageHandler.getText("player-only-command"), (String) null);
            return true;
        }
        Player player = PlayerRegistry.getInstance().get(((org.bukkit.entity.Player) sender).getUniqueId());
        PaisPrefixSelectMenu menu = new PaisPrefixSelectMenu(player);
        menu.open();
        return false;
    }

}
