package org.libertya.api.common;

import org.junit.jupiter.api.Test;
import org.openXpertya.util.DefaultContextProvider;

import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class ScopedCoreContextTest {
    @Test
    void preservesDefaultAndRestoresNestedScopes() {
        ScopedCoreContext provider = new ScopedCoreContext();
        Properties base = new DefaultContextProvider().getContext();
        assertSame(base, provider.getContext());
        Properties first = new Properties();
        first.setProperty("#AD_Client_ID", "101");
        Properties second = new Properties();
        second.setProperty("#AD_Client_ID", "202");

        try (ScopedCoreContext.Scope outer = ScopedCoreContext.open(first)) {
            Properties outerContext = provider.getContext();
            assertEquals("101", outerContext.getProperty("#AD_Client_ID"));
            assertNotSame(first, outerContext);
            outerContext.setProperty("#AD_Client_ID", "303");
            assertEquals("101", first.getProperty("#AD_Client_ID"));
            try (ScopedCoreContext.Scope inner = ScopedCoreContext.open(second)) {
                assertEquals("202", provider.getContext().getProperty("#AD_Client_ID"));
            }
            assertSame(outerContext, provider.getContext());
        }
        assertSame(base, provider.getContext());
    }

    @Test
    void contextIsNotSharedBetweenThreads() throws Exception {
        ScopedCoreContext provider = new ScopedCoreContext();
        Properties base = provider.getContext();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try (ScopedCoreContext.Scope scope = ScopedCoreContext.open(new Properties())) {
            assertNotSame(base, provider.getContext());
            assertSame(base, executor.submit(provider::getContext).get());
        } finally {
            executor.shutdownNow();
        }
        assertSame(base, provider.getContext());
    }
}
