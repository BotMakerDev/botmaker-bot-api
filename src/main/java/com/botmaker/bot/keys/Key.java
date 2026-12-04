// SPDX-FileCopyrightText: 2026 LiQiyeDev
// SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0

package com.botmaker.bot.keys;

/**
 * A type of the bot's own data that keys what a run holds (spec {@code 2026-12-04-params-variants-design.md}
 * § Worlds, locks and fact scopes): a game's server, a guild, an account. A record implements it, as the bot's
 * {@code Shapes.java} holds them:
 *
 * <pre>{@code
 * public record Server(String name) implements Key {}
 * }</pre>
 *
 * <p>A run's value of the key is its parameter of that type, dealt or as kept; the type, by its binary name, is the
 * axis. A world's session rule names key types, and a run holding one value of each takes that session; a run lacking
 * one does not. Two bots share a key by linking one library-bot that declares it: their own records of one name are
 * two keys. The host keeps a key's value as a hash of its written value, so an email in one never reaches a file name.
 *
 * <p>A value written {@code Type.none()} is no value: a run holding it lacks the key, as a run with no account dealt
 * holds no session of an account.
 */
public interface Key {

    /**
     * A key that says who plays: the account a run is. A parameter's value may differ per identity, the identity's own
     * edit over this PC's value. A lock names the run's identity by this interface's own name, whatever type the bot
     * holds it as: the bot's first parameter whose type is an identity.
     */
    interface Identity extends Key {}
}
