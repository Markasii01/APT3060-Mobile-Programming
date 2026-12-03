package com.example.smartreader;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Prepares text for the TTS engine.
 *
 * - clean(): removes characters the engine cannot speak (control characters,
 *   broken emoji halves) so they don't cause errors.
 * - split(): divides the text into sentence-sized chunks, each no longer than the
 *   engine's maximum input length. Speaking sentence by sentence also gives
 *   PAUSE/RESUME a natural place to continue from.
 *
 * Plain Java (no Android classes), so it can be tested on its own.
 */
public final class TextChunker {

    private TextChunker() {
    }

    /** A piece of the text: [start, end) offsets into the cleaned string. */
    public static final class Chunk {
        public final int start;
        public final int end;

        Chunk(int start, int end) {
            this.start = start;
            this.end = end;
        }

        public int length() {
            return end - start;
        }
    }

    /** Replaces control characters and unpaired surrogates with spaces. */
    public static String clean(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < text.length() && Character.isLowSurrogate(text.charAt(i + 1))) {
                    sb.append(c).append(text.charAt(i + 1));   // valid pair (e.g. emoji)
                    i++;
                } else {
                    sb.append(' ');
                }
            } else if (Character.isLowSurrogate(c)) {
                sb.append(' ');
            } else if (Character.isISOControl(c) && c != '\n' && c != '\t') {
                sb.append(' ');
            } else if (Character.getType(c) == Character.PRIVATE_USE
                    || Character.getType(c) == Character.UNASSIGNED) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** True if the text contains at least one letter or digit to read out. */
    public static boolean hasSpeakableContent(String text) {
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) return true;
            i += Character.charCount(cp);
        }
        return false;
    }

    /** Splits text into sentence chunks of at most maxLength characters. */
    public static List<Chunk> split(String text, int maxLength, Locale locale) {
        List<Chunk> chunks = new ArrayList<>();
        if (maxLength < 1) maxLength = 1;

        BreakIterator sentences = BreakIterator.getSentenceInstance(locale);
        sentences.setText(text);
        int start = sentences.first();
        for (int end = sentences.next(); end != BreakIterator.DONE; start = end, end = sentences.next()) {
            addPiece(text, start, end, maxLength, chunks);
        }
        return chunks;
    }

    /** Adds one sentence, breaking it at spaces (or hard) if it is too long. */
    private static void addPiece(String text, int start, int end, int maxLength, List<Chunk> out) {
        // skip leading/trailing whitespace
        while (start < end && Character.isWhitespace(text.charAt(start))) start++;
        while (end > start && Character.isWhitespace(text.charAt(end - 1))) end--;
        if (start >= end) return;

        while (end - start > maxLength) {
            int cut = start + maxLength;
            int space = text.lastIndexOf(' ', cut);
            if (space > start) cut = space;                 // break between words
            else if (Character.isLowSurrogate(text.charAt(cut))) cut--;  // never split an emoji
            out.add(new Chunk(start, cut));
            start = cut;
            while (start < end && Character.isWhitespace(text.charAt(start))) start++;
        }
        if (start < end) out.add(new Chunk(start, end));
    }
}
