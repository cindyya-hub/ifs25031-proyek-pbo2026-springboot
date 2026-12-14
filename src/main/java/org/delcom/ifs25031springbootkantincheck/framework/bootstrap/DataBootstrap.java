package org.delcom.ifs25031springbootkantincheck.framework.bootstrap;

import org.delcom.ifs25031springbootkantincheck.config.SchemaInitializer;
import org.delcom.ifs25031springbootkantincheck.usecase.SeedUseCase;
import org.springframework.stereotype.Component;

/**
 * Menyiapkan skema dan data contoh sebelum halaman Vaadin dirender.
 *
 * <p>API tetap memakai {@code SeedInterceptor} yang lazy, sedangkan UI Vaadin
 * tidak melewati Spring MVC sehingga bootstrap dipanggil eksplisit sekali per
 * proses. Operasi di dalamnya idempoten.</p>
 */
@Component
public class DataBootstrap {

    private final SchemaInitializer schemaInitializer;
    private final SeedUseCase seedUseCase;
    private volatile boolean ready;

    public DataBootstrap(SchemaInitializer schemaInitializer, SeedUseCase seedUseCase) {
        this.schemaInitializer = schemaInitializer;
        this.seedUseCase = seedUseCase;
    }

    public void ensureReady() {
        if (ready) {
            return;
        }
        synchronized (this) {
            if (ready) {
                return;
            }
            schemaInitializer.initializeOnce();
            seedUseCase.ensureSeeded();
            ready = true;
        }
    }
}
