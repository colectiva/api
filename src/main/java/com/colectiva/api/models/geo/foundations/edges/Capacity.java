package com.colectiva.api.models.geo.foundations.edges;

public enum Capacity {
    CANOE(10),
    LANCHA(20),
    MOTORBOAT(30),
    BOAT(40),
    COLECTIVA(50),
    CATAMARAN(60),
    BIG_CATAMARAN(70),
    CARGO(80),
    BARGE(90),
    SHIP(100);

    private final int value;
    Capacity(int value) {
        this.value = value;
    }
    public int intValue() {
        return this.value;
    }

}
