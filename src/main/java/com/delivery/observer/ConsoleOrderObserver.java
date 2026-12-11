package com.delivery.observer;

public class ConsoleOrderObserver extends AbstractOrderNotifier {

    public ConsoleOrderObserver() {
        super("NOTIFICATION");
    }

    @Override
    protected String verb() {
        return "changed status to";
    }
}
