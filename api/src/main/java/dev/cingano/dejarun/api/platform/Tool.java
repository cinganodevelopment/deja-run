package dev.cingano.dejarun.api.platform;

/**
 * An item a player holds in the hotbar to do something in the game, such as placing a base. It cannot be
 * dropped or moved. {@code id} tells the tools apart when one is used, {@code material} is the Minecraft
 * item it looks like, such as {@code CLOCK}, and {@code slot} its place in the hotbar, from 0 to 8. Chat
 * colors in the name and the description are written with the {@code §} sign.
 */
public record Tool(String id, String material, int slot, String name, String description) {
}
