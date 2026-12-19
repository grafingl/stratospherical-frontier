package com.Apothic0n.StratosphericalExpansion.frontier.client.preview;

import javax.annotation.Nullable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Computes preview pictures on one background thread. A new request makes every older one stop at its next check,
 * and asking again for the picture already being shown costs nothing.
 */
public final class PreviewGenerator implements AutoCloseable {
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Stratospherical Frontier preview");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        return thread;
    });
    private final AtomicLong generation = new AtomicLong();
    private final AtomicReference<PreviewImage> latest = new AtomicReference<>();
    private final AtomicReference<String> failure = new AtomicReference<>();
    private volatile boolean busy;
    @Nullable
    private PreviewWorld cachedWorld;
    @Nullable
    private PreviewRequest cachedRequest;

    /** Starts computing a picture unless the same world and view were already asked for. */
    public void request(PreviewWorld world, PreviewRequest request) {
        if (world == cachedWorld && request.equals(cachedRequest)) {
            return;
        }
        cachedWorld = world;
        cachedRequest = request;
        long mine = generation.incrementAndGet();
        BooleanSupplier cancelled = () -> generation.get() != mine;
        busy = true;
        executor.execute(() -> {
            if (cancelled.getAsBoolean()) {
                return;
            }
            try {
                PreviewImage image = switch (request.mode()) {
                    case TOP -> PreviewRenderer.top(world, request, cancelled);
                    case SIDE -> PreviewRenderer.side(world, request, cancelled);
                    case SECTION -> PreviewRenderer.section(world, request, cancelled);
                    case VIEW_3D -> PreviewRenderer.heightField(world, request, cancelled);
                };
                if (image != null && !cancelled.getAsBoolean()) {
                    latest.set(image);
                    failure.set(null);
                }
            } catch (RuntimeException e) {
                failure.set(e.toString());
            } finally {
                if (!cancelled.getAsBoolean()) {
                    busy = false;
                }
            }
        });
    }

    /** Forgets the last request so the next one is computed again even if it is the same. */
    public void invalidate() {
        cachedRequest = null;
    }

    /** The newest finished picture, taken once. */
    @Nullable
    public PreviewImage takeResult() {
        return latest.getAndSet(null);
    }

    public boolean isBusy() {
        return busy;
    }

    @Nullable
    public String failure() {
        return failure.get();
    }

    @Override
    public void close() {
        generation.incrementAndGet();
        executor.shutdownNow();
    }
}
