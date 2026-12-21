package org.libertya.api.common;

import org.openXpertya.util.DefaultContextProvider;
import java.util.Properties;

/**
 * Contexto de CORE para operaciones que consultan Env.getCtx() internamente.
 * Sin un alcance explícito se conserva el contexto global histórico de la API.
 * No se propaga a otros hilos; el llamador debe cerrar el alcance en el mismo hilo.
 */
public final class ScopedCoreContext extends DefaultContextProvider {
    private static final ThreadLocal<Properties> current = new ThreadLocal<>();

    @Override
    public Properties getContext() {
        Properties ctx = current.get();
        return ctx == null ? super.getContext() : ctx;
    }

    public static Scope open(Properties ctx) {
        if (ctx == null) throw new IllegalArgumentException("Contexto requerido");
        Properties previous = current.get();
        Properties copy = new Properties();
        copy.putAll(ctx);
        current.set(copy);
        return new Scope(previous, copy);
    }

    public static final class Scope implements AutoCloseable {
        private final Properties previous;
        private final Properties active;
        private boolean closed;

        private Scope(Properties previous, Properties active) {
            this.previous = previous;
            this.active = active;
        }

        @Override
        public void close() {
            if (closed) return;
            if (current.get() != active)
                throw new IllegalStateException("El alcance debe cerrarse en orden y en el mismo hilo");
            if (previous == null) current.remove();
            else current.set(previous);
            closed = true;
        }
    }
}
