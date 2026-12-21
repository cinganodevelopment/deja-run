package dev.cingano.dejarun.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.cingano.dejarun.fake.FakePlayer;
import java.util.List;
import org.junit.jupiter.api.Test;

class CompletionTest {

    private final FakePlayer player = new FakePlayer();

    @Test
    void wordsOfTheFirstArgumentAreNotOfferedForTheOthers() {
        var completion = Completion.firstArgument(() -> List.of("corridor", "tunnel"));

        assertEquals(List.of("corridor", "tunnel"), completion.words(player, 0));
        assertEquals(List.of(), completion.words(player, 1));
    }
}
