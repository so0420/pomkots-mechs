package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight;

public enum FlightMode {
    NORMAL,
    GERWALK,
    FLIGHT;

    private static final FlightMode[] VALUES = values();

    public static FlightMode fromId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NORMAL;
    }
}
