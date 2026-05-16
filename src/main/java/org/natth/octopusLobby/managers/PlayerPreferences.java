package org.natth.octopusLobby.managers;

public class PlayerPreferences {
    private boolean vidaJugadores = true;
    private boolean vueloLobby = false;
    private String solicitudes = "TODOS";
    private String solicitudesParty = "TODOS";
    private String privacidadPerfil = "TODOS";
    private boolean silencioEfectos = false;
    private String visibilidadJugadores = "TODOS";
    private String privacidadMensajes = "TODOS";
    private String mensajesPrivados = "TODOS";
    private boolean notificaciones = true;
    private boolean monturaEnabled = false; // Permite que otros jugadores se monten en la cabeza
    private String idioma = "en";

    // Default constructor
    public PlayerPreferences() {
    }

    public boolean isVidaJugadores() {
        return vidaJugadores;
    }

    public void setVidaJugadores(boolean vidaJugadores) {
        this.vidaJugadores = vidaJugadores;
    }

    public boolean isVueloLobby() {
        return vueloLobby;
    }

    public void setVueloLobby(boolean vueloLobby) {
        this.vueloLobby = vueloLobby;
    }

    public String getSolicitudes() {
        return solicitudes;
    }

    public void setSolicitudes(String solicitudes) {
        this.solicitudes = solicitudes;
    }

    public String getSolicitudesParty() {
        return solicitudesParty;
    }

    public void setSolicitudesParty(String solicitudesParty) {
        this.solicitudesParty = solicitudesParty;
    }

    public String getPrivacidadPerfil() {
        return privacidadPerfil;
    }

    public void setPrivacidadPerfil(String privacidadPerfil) {
        this.privacidadPerfil = privacidadPerfil;
    }

    public boolean isSilencioEfectos() {
        return silencioEfectos;
    }

    public void setSilencioEfectos(boolean silencioEfectos) {
        this.silencioEfectos = silencioEfectos;
    }

    public String getVisibilidadJugadores() {
        return visibilidadJugadores;
    }

    public void setVisibilidadJugadores(String visibilidadJugadores) {
        this.visibilidadJugadores = visibilidadJugadores;
    }

    public String getPrivacidadMensajes() {
        return privacidadMensajes;
    }

    public void setPrivacidadMensajes(String privacidadMensajes) {
        this.privacidadMensajes = privacidadMensajes;
    }

    public String getMensajesPrivados() {
        return mensajesPrivados;
    }

    public void setMensajesPrivados(String mensajesPrivados) {
        this.mensajesPrivados = mensajesPrivados;
    }

    public boolean isNotificaciones() {
        return notificaciones;
    }

    public void setNotificaciones(boolean notificaciones) {
        this.notificaciones = notificaciones;
    }

    public String getIdioma() {
        return idioma;
    }

    public void setIdioma(String idioma) {
        this.idioma = idioma;
    }

    public boolean isMonturaEnabled() {
        return monturaEnabled;
    }

    public void setMonturaEnabled(boolean monturaEnabled) {
        this.monturaEnabled = monturaEnabled;
    }
}
