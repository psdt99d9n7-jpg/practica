package ru.passportpower.model;

/** Строка рейтинга паспортов. */
public record PassportRank(int place, Country passport, int visaFree, int onArrival, int eta) {

    /** Сколько стран доступно без заранее оформленной визы. */
    public int score() {
        return visaFree + onArrival + eta;
    }
}
