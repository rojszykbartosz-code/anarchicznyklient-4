package pl.visualmod;

// accent to numer koloru z Config (0 = tęcza)
public record Theme(String name, int window, int side, int card, int hover, int text, int muted, int track,
                    int accent, boolean light) {
    public static final Theme[] ALL = {
            new Theme("Grafit", 0xFF111216, 0xFF16171C, 0xFF1B1D23, 0xFF23262E, 0xFFECEDEF, 0xFF8A8F9C,
                    0xFF2E323C, 2, false),
            new Theme("Ocean", 0xFF08121C, 0xFF0C1A28, 0xFF102233, 0xFF17324A, 0xFFEAF6FF, 0xFF7696B0,
                    0xFF24445E, 2, false),
            new Theme("Jasny", 0xFFF2F2F6, 0xFFE4E4EC, 0xFFFFFFFF, 0xFFE9E9F4, 0xFF181820, 0xFF70707E,
                    0xFFC4C4D0, 6, true)
    };

    public static Theme current() {
        return ALL[Math.floorMod(Config.d.theme, ALL.length)];
    }
}
