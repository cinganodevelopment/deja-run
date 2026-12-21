package dev.cingano.dejarun.config;

public final class InvalidConfigException extends IllegalStateException {

    public InvalidConfigException(String file, Exception cause) {
        super(file + ": " + cause.getMessage(), cause);
    }

    InvalidConfigException(String file, String path, String expected, Object found) {
        super(file + ": " + path + " must be " + expected + ", found " + found);
    }
}
