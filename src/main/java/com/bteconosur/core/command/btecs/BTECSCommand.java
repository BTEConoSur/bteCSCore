package com.bteconosur.core.command.btecs;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.command.GenericHelpCommand;
import com.bteconosur.core.command.btecs.defaultgroup.BTECSDefaultCommand;
import com.bteconosur.core.command.btecs.restart.BTECSRestartCommand;
import com.bteconosur.core.command.btecs.test.BTECSTestCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.registry.PlayerRegistry;

import org.bukkit.command.CommandSender;

public class BTECSCommand extends BaseCommand {

    public BTECSCommand() {
        super("btecs", null, "btecs.command.btecs", CommandMode.BOTH);
        this.addSubcommand(new BTECSReloadCommand());
        this.addSubcommand(new BTECSTestCommand());
        this.addSubcommand(new BTECSCountrySizesCommand());
        this.addSubcommand(new BTECSCheckSyncProyectos());
        this.addSubcommand(new BTECSCheckSyncTourStops());
        this.addSubcommand(new BTECSSyncWeb());
        this.addSubcommand(new BTECSDefaultCommand());
        this.addSubcommand(new BTECSRestartCommand());
        this.addSubcommand(new BTECSRestartStatusCommand());
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Language language = Language.getDefault();
        if (sender instanceof org.bukkit.entity.Player) language = PlayerRegistry.getInstance().get(sender).getLanguage();
        String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand());
        PlayerLogger.info(sender, message, (String) null);
        return true;
    }

}
