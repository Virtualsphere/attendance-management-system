package com.virtualsphere.attendance.ui;

import java.awt.Component;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.SwingWorker;

import com.virtualsphere.attendance.net.ApiException;

/** Runs a backend call on a worker thread and hands the result (or error) back on the Swing thread. */
public final class Async {

	@FunctionalInterface
	public interface Call<T> {
		T run() throws Exception;
	}

	/** Errors are shown in a dialog over {@code owner}, except an expired session, which the main window handles. */
	public static <T> void run(Component owner, Call<T> call, Consumer<T> onSuccess) {
		run(call, onSuccess, error -> {
			if (!(error instanceof ApiException api && api.isUnauthorized())) {
				Dialogs.error(owner, error);
			}
		});
	}

	public static <T> void run(Call<T> call, Consumer<T> onSuccess, Consumer<Exception> onError) {
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return call.run();
			}

			@Override
			protected void done() {
				try {
					onSuccess.accept(get());
				} catch (ExecutionException e) {
					onError.accept(e.getCause() instanceof Exception cause ? cause : e);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
		}.execute();
	}

	private Async() {
	}
}
