package vicent.bellver.caverunnerandroid;

/**
 * Estats possibles del cicle de vida del joc Cave Runner.
 */
public enum GameState {
    //<editor-fold desc="PROPIETATS">
    MENU("Menú principal"),
    PLAYING("Jugant"),
    PAUSED("Pausa"),
    GAME_OVER("Fi de la partida");

    private final String descripcio;
    //</editor-fold>

    //<editor-fold desc="CONSTRUCTORS">
    GameState(String descripcio) {
        this.descripcio = descripcio;
    }
    //</editor-fold>

    //<editor-fold desc="GETTERS & SETTERS">
    public String getDescripcio() {
        return descripcio;
    }
    //</editor-fold>

    //<editor-fold desc="MÈTODES">
    /**
     * Indica si el joc es troba en una partida activa o pausada.
     *
     * @return cert si la partida està iniciada
     */
    public boolean isPartidaActiva() {
        return this == PLAYING || this == PAUSED;
    }
    //</editor-fold>
}
