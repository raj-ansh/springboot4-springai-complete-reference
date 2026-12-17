package com.supporthub.kb;

/** A reusable answer agents insert with a shortcut such as "/reset". */
public record CannedReply(Long id, String shortcut, String text, int useCount) {
}
