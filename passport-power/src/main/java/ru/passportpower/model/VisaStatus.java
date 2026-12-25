package ru.passportpower.model;

/** Тип въезда. */
public enum VisaStatus {
    VISA_FREE("Без визы", true, true),
    VISA_ON_ARRIVAL("Виза по прибытии", true, true),
    ETA("eTA (эл. разрешение)", true, true),
    E_VISA("Электронная виза", false, true),
    VISA_REQUIRED("Нужна виза", false, false),
    NO_ADMISSION("Въезд запрещён", false, false);

    private final String title;
    private final boolean withoutPriorVisa;
    private final boolean daysAllowed;

    VisaStatus(String title, boolean withoutPriorVisa, boolean daysAllowed) {
        this.title = title;
        this.withoutPriorVisa = withoutPriorVisa;
        this.daysAllowed = daysAllowed;
    }

    /** Учитывается ли в «силе паспорта». */
    public boolean isWithoutPriorVisa() {
        return withoutPriorVisa;
    }

    /** Имеет ли смысл срок пребывания. */
    public boolean isDaysAllowed() {
        return daysAllowed;
    }

    @Override
    public String toString() {
        return title;
    }
}
