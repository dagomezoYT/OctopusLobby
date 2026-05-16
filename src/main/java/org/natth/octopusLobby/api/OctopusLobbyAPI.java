package org.natth.octopusLobby.api;

import org.bukkit.entity.Player;
import org.natth.octopusLobby.OctopusLobby;
import org.natth.octopusLobby.managers.PlayerPreferences;

import java.util.UUID;

/**
 * OctopusLobbyAPI
 * API para facilitar el acceso a la información y preferencias de los jugadores
 * desde otros plugins de la red.
 */
public class OctopusLobbyAPI {

    private static OctopusLobby plugin;

    /**
     * Inicializa la API (debe llamarse internamente por el plugin principal).
     */
    public static void init(OctopusLobby instance) {
        plugin = instance;
    }

    /**
     * Obtiene las preferencias completas de un jugador.
     * 
     * @param uuid UUID del jugador
     * @return El objeto PlayerPreferences o null si la API no está inicializada
     */
    public static PlayerPreferences getPreferences(UUID uuid) {
        if (plugin == null)
            return null;
        return plugin.getPreferencesManager().getPreferences(uuid);
    }

    /**
     * Obtiene las preferencias completas de un jugador.
     * 
     * @param player El jugador online
     * @return El objeto PlayerPreferences o null
     */
    public static PlayerPreferences getPreferences(Player player) {
        return getPreferences(player.getUniqueId());
    }

    // ----- Métodos Rápidos de Consulta -----

    /**
     * Comprueba si un jugador tiene activado ver la vida de los demás.
     */
    public static boolean isVidaJugadoresActiva(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null && prefs.isVidaJugadores();
    }

    /**
     * Comprueba quién puede enviarle mensajes privados a este jugador.
     * 
     * @return "TODOS", "AMIGOS Y PARTY", o "NADIE"
     */
    public static String getEstadoMensajesPrivados(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null ? prefs.getMensajesPrivados() : "TODOS";
    }

    /**
     * Comprueba si el jugador tiene silenciados los efectos especiales.
     */
    public static boolean isSilencioEfectosActivo(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null && prefs.isSilencioEfectos();
    }

    /**
     * Comprueba si el jugador tiene activado el vuelo en el lobby.
     */
    public static boolean isVueloLobbyActivo(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null && prefs.isVueloLobby();
    }

    /**
     * Comprueba quién puede enviarle solicitudes de party a este jugador.
     * 
     * @return "TODOS", "AMIGOS Y PARTY", o "NADIE"
     */
    public static String getEstadoSolicitudesParty(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null ? prefs.getSolicitudesParty() : "TODOS";
    }

    /**
     * Comprueba el estado de privacidad del perfil del jugador.
     * 
     * @return "TODOS", "AMIGOS Y PARTY", o "NADIE"
     */
    public static String getPrivacidadPerfil(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null ? prefs.getPrivacidadPerfil() : "TODOS";
    }

    /**
     * Comprueba quién puede ver al jugador, o a quiénes puede ver.
     * 
     * @return "TODOS", "AMIGOS Y PARTY", o "NADIE"
     */
    public static String getVisibilidadJugadores(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null ? prefs.getVisibilidadJugadores() : "TODOS";
    }

    /**
     * Comprueba el estado de privacidad de los mensajes del jugador.
     * 
     * @return "TODOS", "AMIGOS Y PARTY", o "NADIE"
     */
    public static String getPrivacidadMensajes(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null ? prefs.getPrivacidadMensajes() : "TODOS";
    }

    /**
     * Comprueba si el jugador tiene las notificaciones activadas.
     */
    public static boolean isNotificacionesActivas(UUID uuid) {
        PlayerPreferences prefs = getPreferences(uuid);
        return prefs != null && prefs.isNotificaciones();
    }
}
