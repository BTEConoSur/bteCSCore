package com.bteconosur.discord.command;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import com.bteconosur.core.BTEConoSur;
import com.bteconosur.core.chat.ChatUtil;
import com.bteconosur.core.config.Language;
import com.bteconosur.core.config.LanguageHandler;
import com.bteconosur.core.util.ConsoleLogger;
import com.bteconosur.db.model.Pais;
import com.bteconosur.db.model.Player;
import com.bteconosur.db.registry.PaisRegistry;
import com.bteconosur.db.registry.PlayerRegistry;
import com.bteconosur.db.util.PlaceholderUtils;

import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.utils.FileUpload;

public class DsProgresoPaisCommand extends DsSubcommand {

    public DsProgresoPaisCommand() {
        super("pais", LanguageHandler.getText("ds-help.discord.commands.progreso.pais.description") , 
            crearOpcionesPais()
        );
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue(hook -> {
            Long userId = event.getUser().getIdLong();
            Player player = PlayerRegistry.getInstance().findByDiscordId(userId);
            Language language = player != null ? player.getLanguage() : Language.getDefault();
            OptionMapping opcionPais = event.getOption("pais");
            String nombrePais = opcionPais == null ? "" : opcionPais.getAsString();
            Pais pais = PaisRegistry.getInstance().get(nombrePais);
            if (pais == null) {
                String mensaje = LanguageHandler.getText(language, "pais-not-found").replace("%search%", nombrePais);
                hook.editOriginal(mensaje).queue(
                    success -> {},
                    error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
                );
                return;
            }

            MessageEmbed embed = ChatUtil.getDsProgesoPais(language, pais);
            String formatoImagen = config.getString("discord-country-progress-image");
            if (formatoImagen == null || formatoImagen.isBlank()) {
                ConsoleLogger.error("Falta configurar un formato válido en config.yml: discord-country-progress-image");
                hook.editOriginalEmbeds(embed).queue(
                    success -> {},
                    error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
                );
                return;
            }

            String nombreImagen = PlaceholderUtils.replaceDS(formatoImagen, language, pais);
            File carpetaAssets = new File(BTEConoSur.getInstance().getDataFolder(), "images/assets");
            File imagen = new File(carpetaAssets, nombreImagen);
            if (!imagen.isFile()) {
                ConsoleLogger.error("No se encontró la imagen de assets para " + pais.getNombre() + ": " + imagen.getAbsolutePath());
                hook.editOriginalEmbeds(embed).queue(
                    success -> {},
                    error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
                );
                return;
            }

            hook.editOriginalEmbeds(embed).setFiles(FileUpload.fromData(imagen, "map.png")).queue(
                success -> {},
                error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error)
            );
        }, error -> ConsoleLogger.error(LanguageHandler.getText("ds-error.reply"), error));
    }

    private static List<OptionData> crearOpcionesPais() {
        OptionData opcionPais = new OptionData(OptionType.STRING, "pais", "País cuyo progreso se quiere ver.", true);
        List<Pais> paises = new ArrayList<>(PaisRegistry.getInstance().getList());
        paises.sort(Comparator.comparing(Pais::getNombrePublico, String.CASE_INSENSITIVE_ORDER));
        for (Pais pais : paises) {
            opcionPais.addChoice(pais.getNombrePublico(), pais.getNombre());
        }
        return Arrays.asList(opcionPais);
    }

}
