package com.silverignis.settings;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Live previews share the game model. Apply moves the rollback point. */
public final class SettingsSession {
    private final List<Binding<?>> bindings = new ArrayList<>();
    private final Runnable persist;

    public SettingsSession(Runnable persist) {
        this.persist = persist;
    }

    public <T> void track(Supplier<T> read, Consumer<T> write) {
        bindings.add(new Binding<>(read, write));
    }

    public boolean dirty() {
        return bindings.stream().anyMatch(Binding::changed);
    }

    public void apply() {
        if (!dirty()) return;
        persist.run();
        bindings.forEach(Binding::capture);
    }

    public void discard() {
        bindings.forEach(Binding::restore);
    }

    private static final class Binding<T> {
        final Supplier<T> read;
        final Consumer<T> write;
        T saved;

        Binding(Supplier<T> read, Consumer<T> write) {
            this.read = read;
            this.write = write;
            capture();
        }

        boolean changed() { return !saved.equals(read.get()); }
        void capture() { saved = read.get(); }
        void restore() { write.accept(saved); }
    }
}
