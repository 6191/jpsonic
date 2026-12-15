/*
 * This file is part of Jpsonic and is distributed under the GNU General Public
 * License, version 3 or (at your option) any later version.
 */

package com.tesshu.jpsonic.controller;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.tesshu.jpsonic.controller.OpenSubsonicResponse.Line;
import com.tesshu.jpsonic.controller.OpenSubsonicResponse.StructuredLyrics;
import com.tesshu.jpsonic.persistence.api.entity.MediaFile;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class LrcLyrics {

    private static final Logger LOG = LoggerFactory.getLogger(LrcLyrics.class);
    private static final int MAX_BYTES = 256 * 1024;
    private static final int MAX_EXPANDED_CHARACTERS = 4 * MAX_BYTES;
    private static final Pattern METADATA = Pattern.compile("\\[[A-Za-z][A-Za-z0-9_-]*:[^\\]]*\\]");
    private static final Pattern LEGACY_TIMESTAMPS = Pattern.compile("^(?:\\[\\d+:\\d{2}(?:[.:]\\d+)?\\])+");
    private static final Pattern TIMESTAMP = Pattern.compile("\\[(\\d{1,9}):([0-5]\\d)(?:[.:](\\d+))?\\]");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*\\]", Pattern.CASE_INSENSITIVE);

    private LrcLyrics() {
    }

    static @Nullable String read(MediaFile song) {
        var audio = song.toPath();
        String filename = audio.getFileName().toString();
        int extension = filename.lastIndexOf('.');
        String stem = extension > 0 ? filename.substring(0, extension) : filename;
        var sidecar = audio.resolveSibling(stem + ".lrc");

        if (!Files.isRegularFile(sidecar, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }

        try (var input = Files.newInputStream(sidecar, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = input.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) {
                return null;
            }
            String lrc = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            return lrc.startsWith("\uFEFF") ? lrc.substring(1) : lrc;
        } catch (IOException e) {
            LOG.debug("Unable to read local lyrics for media file {}", song.getId(), e);
            return null;
        }
    }

    static @Nullable String legacyText(@Nullable String lrc) {
        if (lrc == null) {
            return null;
        }
        String lyrics = lrc.lines()
            .filter(line -> !METADATA.matcher(line.strip()).matches())
            .map(line -> LEGACY_TIMESTAMPS.matcher(line).replaceFirst(""))
            .collect(Collectors.joining("\n"))
            .strip();
        return lyrics.isEmpty() ? null : lyrics;
    }

    static @Nullable StructuredLyrics structured(MediaFile song, @Nullable String lrc) {
        if (lrc == null) {
            return null;
        }
        var timed = new ArrayList<Line>();
        var plain = new ArrayList<String>();
        boolean hasTimedText = false;
        long expandedCharacters = 0;
        Integer offset = null;
        for (String line : lrc.lines().toList()) {
            String stripped = line.strip();
            if (METADATA.matcher(stripped).matches()) {
                var offsetMatcher = OFFSET.matcher(stripped);
                if (offsetMatcher.matches()) {
                    try {
                        offset = Integer.valueOf(offsetMatcher.group(1));
                    } catch (NumberFormatException e) {
                        // An out-of-range optional offset does not invalidate the lyrics.
                    }
                }
                continue;
            }

            String text = line.stripLeading();
            var matcher = TIMESTAMP.matcher(text);
            var starts = new ArrayList<Long>();
            while (matcher.lookingAt()) {
                String fraction = matcher.group(3);
                int milliseconds = fraction == null ? 0 : Integer.parseInt((fraction + "00").substring(0, 3));
                starts.add(60_000L * Long.parseLong(matcher.group(1))
                        + 1_000L * Integer.parseInt(matcher.group(2)) + milliseconds);
                matcher.region(matcher.end(), text.length());
            }
            if (starts.isEmpty()) {
                plain.add(line);
            } else {
                String value = text.substring(matcher.regionStart());
                expandedCharacters += (long) value.length() * starts.size();
                if (expandedCharacters > MAX_EXPANDED_CHARACTERS) {
                    return null;
                }
                if (!value.isBlank()) {
                    hasTimedText = true;
                }
                for (long start : starts) {
                    timed.add(new Line(start, value));
                }
            }
        }
        if (hasTimedText) {
            timed.sort(Comparator.comparingLong(Line::startTime));
            return new StructuredLyrics(song.getArtist(), song.getTitle(), offset, true, timed);
        }

        String text = String.join("\n", plain).strip();
        return text.isEmpty() ? null : new StructuredLyrics(song.getArtist(), song.getTitle(), null,
                false, text.lines().map(line -> new Line(null, line)).toList());
    }
}
