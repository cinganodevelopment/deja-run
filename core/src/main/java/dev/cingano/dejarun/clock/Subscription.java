package dev.cingano.dejarun.clock;

@FunctionalInterface
public interface Subscription {

    void cancel();
}
