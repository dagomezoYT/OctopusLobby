package org.natth.octopusLobby.managers;

import org.bukkit.configuration.file.FileConfiguration;
import org.natth.octopusLobby.OctopusLobby;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class DatabaseManager {
    private final OctopusLobby plugin;
    private Connection connection;

    public DatabaseManager(OctopusLobby plugin) {
        this.plugin = plugin;
        connect();
        createTable();
    }

    private void connect() {
        try {
            FileConfiguration config = plugin.getConfig();
            if (!config.getBoolean("database.enabled", true)) {
                return; // Disabled in config
            }
            String type = config.getString("database.type", "SQLITE").toUpperCase();

            if (type.equals("MYSQL")) {
                String host = config.getString("database.mysql.host", "localhost");
                int port = config.getInt("database.mysql.port", 3306);
                String database = config.getString("database.mysql.database", "octopus");
                String username = config.getString("database.mysql.username", "root");
                String password = config.getString("database.mysql.password", "");
                boolean ssl = config.getBoolean("database.mysql.useSSL", false);

                connection = DriverManager.getConnection(
                        "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + ssl, username, password);
                plugin.getLogger().info("Conectado a la base de datos MySQL.");
            } else {
                File dataFolder = new File(plugin.getDataFolder(), "data.db");
                if (!dataFolder.exists()) {
                    dataFolder.getParentFile().mkdirs();
                    dataFolder.createNewFile();
                }
                try {
                    Class.forName("org.sqlite.JDBC");
                } catch (ClassNotFoundException e) {
                    plugin.getLogger().warning(
                            "Tu servidor no tiene el driver de SQLite (suele pasar en versiones antiguas). La base de datos SQLite ha sido desactivada temporalmente. Usa MySQL o actualiza tu servidor.");
                    return;
                }
                connection = DriverManager.getConnection("jdbc:sqlite:" + dataFolder);
                plugin.getLogger().info("Conectado a la base de datos SQLite.");
            }
        } catch (Exception e) {
            plugin.getLogger().severe("Error conectando a la base de datos:");
            e.printStackTrace();
        }
    }

    private void createTable() {
        if (connection == null)
            return;
        try (PreparedStatement ps = connection.prepareStatement("CREATE TABLE IF NOT EXISTS player_preferences (" +
                "uuid VARCHAR(36) PRIMARY KEY, " +
                "vida_jugadores BOOLEAN, " +
                "vuelo_lobby BOOLEAN, " +
                "solicitudes VARCHAR(20), " +
                "solicitudes_party VARCHAR(20), " +
                "privacidad_perfil VARCHAR(20), " +
                "silencio_efectos BOOLEAN, " +
                "visibilidad_jugadores VARCHAR(20), " +
                "privacidad_mensajes VARCHAR(20), " +
                "mensajes_privados VARCHAR(20), " +
                "notificaciones BOOLEAN" +
                ")")) {
            ps.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Initialize language table for cross-server synchronization
        try (PreparedStatement ps = connection.prepareStatement("CREATE TABLE IF NOT EXISTS player_languages (" +
                "uuid VARCHAR(36) PRIMARY KEY, " +
                "locale VARCHAR(10) DEFAULT 'en'" +
                ")")) {
            ps.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public PlayerPreferences loadPreferences(UUID uuid) {
        PlayerPreferences prefs = new PlayerPreferences();
        if (connection == null)
            return prefs;

        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM player_preferences WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                prefs.setVidaJugadores(rs.getBoolean("vida_jugadores"));
                prefs.setVueloLobby(rs.getBoolean("vuelo_lobby"));
                prefs.setSolicitudes(rs.getString("solicitudes"));
                prefs.setSolicitudesParty(rs.getString("solicitudes_party"));
                prefs.setPrivacidadPerfil(rs.getString("privacidad_perfil"));
                prefs.setSilencioEfectos(rs.getBoolean("silencio_efectos"));
                prefs.setVisibilidadJugadores(rs.getString("visibilidad_jugadores"));
                prefs.setPrivacidadMensajes(rs.getString("privacidad_mensajes"));
                prefs.setMensajesPrivados(rs.getString("mensajes_privados"));
                prefs.setNotificaciones(rs.getBoolean("notificaciones"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        try (PreparedStatement psLang = connection
                .prepareStatement("SELECT locale FROM player_languages WHERE uuid = ?")) {
            psLang.setString(1, uuid.toString());
            ResultSet rsLang = psLang.executeQuery();
            if (rsLang.next()) {
                prefs.setIdioma(rsLang.getString("locale"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return prefs;
    }

    public void savePreferences(UUID uuid, PlayerPreferences prefs) {
        if (connection == null)
            return;
        FileConfiguration config = plugin.getConfig();
        String type = config.getString("database.type", "SQLITE").toUpperCase();

        String query;
        if (type.equals("MYSQL")) {
            query = "INSERT INTO player_preferences (uuid, vida_jugadores, vuelo_lobby, solicitudes, solicitudes_party, "
                    +
                    "privacidad_perfil, silencio_efectos, visibilidad_jugadores, privacidad_mensajes, mensajes_privados, notificaciones) "
                    +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                    "ON DUPLICATE KEY UPDATE " +
                    "vida_jugadores=?, vuelo_lobby=?, solicitudes=?, solicitudes_party=?, privacidad_perfil=?, silencio_efectos=?, "
                    +
                    "visibilidad_jugadores=?, privacidad_mensajes=?, mensajes_privados=?, notificaciones=?";
        } else {
            query = "INSERT OR REPLACE INTO player_preferences (uuid, vida_jugadores, vuelo_lobby, solicitudes, solicitudes_party, "
                    +
                    "privacidad_perfil, silencio_efectos, visibilidad_jugadores, privacidad_mensajes, mensajes_privados, notificaciones) "
                    +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        }

        try (PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setString(1, uuid.toString());
            ps.setBoolean(2, prefs.isVidaJugadores());
            ps.setBoolean(3, prefs.isVueloLobby());
            ps.setString(4, prefs.getSolicitudes());
            ps.setString(5, prefs.getSolicitudesParty());
            ps.setString(6, prefs.getPrivacidadPerfil());
            ps.setBoolean(7, prefs.isSilencioEfectos());
            ps.setString(8, prefs.getVisibilidadJugadores());
            ps.setString(9, prefs.getPrivacidadMensajes());
            ps.setString(10, prefs.getMensajesPrivados());
            ps.setBoolean(11, prefs.isNotificaciones());

            if (type.equals("MYSQL")) {
                ps.setBoolean(12, prefs.isVidaJugadores());
                ps.setBoolean(13, prefs.isVueloLobby());
                ps.setString(14, prefs.getSolicitudes());
                ps.setString(15, prefs.getSolicitudesParty());
                ps.setString(16, prefs.getPrivacidadPerfil());
                ps.setBoolean(17, prefs.isSilencioEfectos());
                ps.setString(18, prefs.getVisibilidadJugadores());
                ps.setString(19, prefs.getPrivacidadMensajes());
                ps.setString(20, prefs.getMensajesPrivados());
                ps.setBoolean(21, prefs.isNotificaciones());
            }

            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Save language independently to the synchronized table
        String langQuery;
        if (type.equals("MYSQL")) {
            langQuery = "INSERT INTO player_languages (uuid, locale) VALUES (?, ?) ON DUPLICATE KEY UPDATE locale=?";
        } else {
            langQuery = "INSERT OR REPLACE INTO player_languages (uuid, locale) VALUES (?, ?)";
        }

        try (PreparedStatement psLang = connection.prepareStatement(langQuery)) {
            psLang.setString(1, uuid.toString());
            psLang.setString(2, prefs.getIdioma());
            if (type.equals("MYSQL")) {
                psLang.setString(3, prefs.getIdioma());
            }
            psLang.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
