package tz.co.vodacom.mpesa.b2c.lib.idmask.web;

import tz.co.vodacom.mpesa.b2c.lib.idmask.exception.InvalidMaskedIdException;

/**
 * Remembers the first {@code @UnMask} failure while a controller argument is being resolved.
 *
 * <p>When a converter fails, Spring's {@code TypeConverterDelegate} retries with the default
 * {@code PropertyEditor} for the type. For {@code Long} that editor happily parses {@code "42"}, so a
 * client could send a raw ID and skip masking, and for other values the {@code @UnMask} message is
 * lost. {@link UnMaskArgumentResolver} opens a capture around argument resolution and fails with the
 * recorded exception, whatever the fallback did.
 *
 * @author godfrey.steven
 * @since 0.1.0
 */
final class UnMaskFailures {

    private static final ThreadLocal<Capture> CURRENT = new ThreadLocal<>();

    private UnMaskFailures() {
    }

    /** Starts capturing on this thread. Always pair with {@link Capture#close()}. */
    static Capture open() {
        Capture capture = new Capture(CURRENT.get());
        CURRENT.set(capture);
        return capture;
    }

    /** Records {@code ex} if a capture is open on this thread; otherwise does nothing. */
    static void record(InvalidMaskedIdException ex) {
        Capture capture = CURRENT.get();
        if (capture != null && capture.failure == null) {
            capture.failure = ex;
        }
    }

    static final class Capture implements AutoCloseable {

        private final Capture previous;
        private InvalidMaskedIdException failure;

        private Capture(Capture previous) {
            this.previous = previous;
        }

        /** The first failure recorded while this capture was open, or {@code null}. */
        InvalidMaskedIdException failure() {
            return failure;
        }

        @Override
        public void close() {
            if (previous == null) {
                CURRENT.remove();
            }
            else {
                CURRENT.set(previous);
            }
        }
    }
}
