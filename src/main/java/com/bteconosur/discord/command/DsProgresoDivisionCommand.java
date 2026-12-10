package com.bteconosur.discord.command;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.core.util.DateUtils;
import com.bteconosur.db.model.Division;
import com.bteconosur.db.model.Interaction;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.InteractionRegistry;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.util.InteractionKey;

import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

public class DsProgresoDivisionCommand extends DsSubcommand {

    public DsProgresoDivisionCommand() {
        super("division", LanguageHandler.getText("ds-help.discord.commands.progreso.division.description"), 
            createOptions()
        );
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue(
            hook -> {
                Long userId = event.getUser().getIdLong();
                Player player = PlayerRegistry.getInstance().findByDiscordId(userId);
                Language language = player != null ? player.getLanguage() : Language.getDefault();
                OptionMapping searchOp = event.getOption("búsqueda");
                String search = searchOp == null ? "" : searchOp.getAsString();
                OptionMapping countryOp = event.getOption("pais");
                String countryName = countryOp == null ? null : countryOp.getAsString();
                Pais pais = countryName == null ? null : PaisRegistry.getInstance().get(countryName);
                if (countryName != null && pais == null) {
                    String message = LanguageHandler.getText(language, "pais-not-found").replace("%search%", countryName);
                    hook.editOriginal(message).queue(
                        success -> {},
                        error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
                    );
                    return;
                }
                int page = 1;
                List<Division> results = PaisRegistry.getInstance().findDivisisionBySearch(search, pais == null ? null : pais.getId());
                MessageEmbed embed = ChatUtil.getDsProgresoDivisionSearch(language, page, search, pais, results.size());
                int totalPages = Math.max(1, (int) Math.ceil(results.size() / (double) 25));

                List<Button> buttons = new ArrayList<>();
                Button previousButton = Button.success("ds-progreso-division-previous", LanguageHandler.getText(language, "ds-progreso.division.search.previous-page"));
                Button nextButton = Button.success("ds-progreso-division-next", LanguageHandler.getText(language, "ds-progreso.division.search.next-page"));
                String pageButton = LanguageHandler.getText(language, "ds-progreso.division.search.page")
                    .replace("%currentPage%", String.valueOf(page))
                    .replace("%totalPages%", String.valueOf(totalPages));
                if (page == 1) previousButton = previousButton.asDisabled();
                if (page == totalPages) nextButton = nextButton.asDisabled();

                buttons.add(previousButton);
                buttons.add(Button.secondary("ds-progreso-division-page", pageButton).asDisabled());
                buttons.add(nextButton);
                buttons.add(Button.danger("ds-progreso-division-cancel", LanguageHandler.getText(language, "ds-progreso.division.search.cancel")));

                List<SelectOption> selectOptions = new ArrayList<>();
                for (Division division : results.stream().limit(25).toList()) {
                    String name = LanguageHandler.replaceDS("ds-progreso.division.search.field-name", language, division);
                    String description = LanguageHandler.replaceDS("ds-progreso.division.search.field-desc", language, division);
                    selectOptions.add(SelectOption.of(name, String.valueOf(division.getId())).withDescription(description));
                }

                List<ActionRow> components = new ArrayList<>();
                if (!selectOptions.isEmpty()) {
                    StringSelectMenu selectMenu = StringSelectMenu.create("command")
                        .setPlaceholder(LanguageHandler.getText(language, "ds-progreso.division.search.placeholder"))
                        .addOptions(selectOptions)
                        .build();
                    components.add(ActionRow.of(selectMenu));
                }
                components.add(ActionRow.of(buttons));

                Instant now = DateUtils.instantOffset();
                Instant expiration = now.plusSeconds(config.getInt("interaction-expirations.progreso-division") * 60L);
                Interaction ctx = new Interaction(
                    player != null ? player.getUuid() : null,
                    InteractionKey.PROGRESO_COMMAND,
                    now,
                    expiration
                );
                ctx.setChannelId(event.getChannel().getIdLong());
                ctx.addPayloadValue("page", page);
                ctx.addPayloadValue("search", search);
                if (pais != null) ctx.addPayloadValue("pais", pais.getId());

                hook.editOriginalEmbeds(embed)
                    .setComponents(components.toArray(new ActionRow[0]))
                    .queue(
                        message -> {
                            ctx.setMessageId(message.getIdLong());
                            InteractionRegistry.getInstance().load(ctx);
                        },
                        error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.edit"), error)
                    );
            },
            error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
        );
    }

    private static List<OptionData> createOptions() {
        OptionData searchOption = new OptionData(OptionType.STRING, "búsqueda", "División a buscar", true);
        OptionData countryOption = new OptionData(OptionType.STRING, "pais", "País donde buscar la división.", false);
        List<Pais> paises = new ArrayList<>(PaisRegistry.getInstance().getList());
        paises.sort(Comparator.comparing(Pais::getNombrePublico, String.CASE_INSENSITIVE_ORDER));
        for (Pais pais : paises) {
            countryOption.addChoice(pais.getNombrePublico(), pais.getNombre());
        }
        return Arrays.asList(searchOption, countryOption);
    }

}
