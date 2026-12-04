package dev.nocopa.itemcontrol.gui;

public enum ConfirmAction {
    RESET_STAGE("reset-stage"),
    CONFIRM_STAGE("confirm-stage"),
    RESET_ALL("reset-all");

    private final String key;

    ConfirmAction(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
