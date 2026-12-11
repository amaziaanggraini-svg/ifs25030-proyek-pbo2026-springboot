package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.shared.Registration;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/**
 * Menjalankan pekerjaan lambat (panggilan AI) di thread lain dan memeriksa hasilnya dengan polling.
 * Polling dipilih (bukan @Push) agar tetap jalan di balik reverse proxy server deploy.
 */
final class AsyncTasks {

    private AsyncTasks() {
    }

    /**
     * Semua data yang butuh sesi (mis. userId) harus diambil SEBELUM memanggil run(),
     * karena VaadinSession tidak tersedia di thread lain.
     */
    static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<String> onError, Runnable onFinish) {
        UI ui = UI.getCurrent();
        CompletableFuture<T> future = CompletableFuture.supplyAsync(() -> {
            try {
                return task.call();
            } catch (Exception ex) {
                throw new CompletionException(ex);
            }
        });

        ui.setPollInterval(500);
        Registration[] registration = new Registration[1];
        registration[0] = ui.addPollListener(event -> {
            if (!future.isDone()) {
                return;
            }
            registration[0].remove();
            ui.setPollInterval(-1);
            onFinish.run();
            try {
                onSuccess.accept(future.join());
            } catch (CompletionException ex) {
                Throwable cause = ex.getCause();
                boolean domainError = cause instanceof org.delcom.ifs25030springbootartchallenge.domain.exception.DomainException;
                onError.accept(domainError ? cause.getMessage() : "Terjadi kesalahan tak terduga");
            }
        });
    }
}
