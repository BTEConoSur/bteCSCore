package com.bteconosur.core.command.reviewer;

import org.bukkit.command.CommandSender;

import com.bteconosur.core.command.BaseCommand;
import com.bteconosur.core.command.GenericHelpCommand;
import com.bteconosur.core.command.reviewer.review.ReviewerReviewCommand;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.PlayerLogger;
import com.bteconosur.db.registry.PlayerRegistry;

public class ReviewerCommand extends BaseCommand {

    public ReviewerCommand() {
        super("reviewer", null, "btecs.command.reviewer", CommandMode.BOTH);
        this.addSubcommand(new ReviewerConfigCommand());
        this.addSubcommand(new ReviewerReviewCommand());
        this.addSubcommand(new ProjectPromoteCommand());
        this.addSubcommand(new ReviewerToggleBypassCommand());
        this.addSubcommand(new ReviewerListCommand());
        this.addSubcommand(new GenericHelpCommand(this));
    }

    @Override
    protected boolean onCommand(CommandSender sender, String[] args) {
        Language language = Language.getDefault();
        if (sender instanceof org.bukkit.entity.Player) {
            language = PlayerRegistry.getInstance().get(sender).getLanguage();
        }
        String message = LanguageHandler.getText(language, "help-command-usage").replace("%comando%", getFullCommand());
        PlayerLogger.info(sender, message, (String) null);
        return true;
    }

}
