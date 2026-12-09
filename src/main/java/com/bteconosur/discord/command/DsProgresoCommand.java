package com.bteconosur.discord.command;

import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.discord.util.CommandMode;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

public class DsProgresoCommand extends DsCommand {

    public DsProgresoCommand() {
        super("progreso", LanguageHandler.getText("ds-help.discord.commands.progreso.description"), 
            null,
            null,
            CommandMode.GLOBAL
        );
        
        addSubcommand(new DsProgresoMiembrosCommand());
        addSubcommand(new DsProgresoGlobalCommand());
        addSubcommand(new DsProgresoDivisionCommand());
        addSubcommand(new DsProgresoPaisCommand());
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.reply("No deberías ver esto :)").setEphemeral(true).queue(
            success -> {},
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
        );
    }

}
