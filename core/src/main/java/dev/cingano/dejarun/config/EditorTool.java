package dev.cingano.dejarun.config;

import java.util.Optional;

/**
 * The tools an administrator holds while preparing an arena. The key names the tool in {@code config.yml}
 * and in {@code messages.yml}, and tells it apart when it is used.
 */
public enum EditorTool {

    FIRST_BASE("first-base", Message.TOOL_FIRST_BASE, Message.TOOL_FIRST_BASE_DESCRIPTION),
    SECOND_BASE("second-base", Message.TOOL_SECOND_BASE, Message.TOOL_SECOND_BASE_DESCRIPTION),
    TEST_RUN("test-run", Message.TOOL_TEST_RUN, Message.TOOL_TEST_RUN_DESCRIPTION),
    SAVE("save", Message.TOOL_SAVE, Message.TOOL_SAVE_DESCRIPTION),
    CANCEL("cancel", Message.TOOL_CANCEL, Message.TOOL_CANCEL_DESCRIPTION);

    private final String key;
    private final Message label;
    private final Message description;

    EditorTool(String key, Message label, Message description) {
        this.key = key;
        this.label = label;
        this.description = description;
    }

    public static Optional<EditorTool> byKey(String key) {
        for (EditorTool tool : values()) {
            if (tool.key.equals(key)) {
                return Optional.of(tool);
            }
        }
        return Optional.empty();
    }

    public String key() {
        return key;
    }

    public Message label() {
        return label;
    }

    public Message description() {
        return description;
    }
}
