/*
 * This file is part of Jpsonic and is distributed under the GNU General Public
 * License, version 3 or (at your option) any later version.
 */

package com.tesshu.jpsonic.controller;

import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlValue;
import org.checkerframework.checker.nullness.qual.Nullable;

@XmlRootElement(name = "subsonic-response", namespace = OpenSubsonicResponse.NAMESPACE)
@XmlAccessorType(XmlAccessType.FIELD)
final class OpenSubsonicResponse {

    static final String NAMESPACE = "http://subsonic.org/restapi";

    @XmlAttribute
    private final String status = "ok";
    @XmlAttribute
    private final String type = "Jpsonic";
    @XmlAttribute
    private final boolean openSubsonic = true;
    @XmlAttribute
    private String version;
    @XmlAttribute
    private String serverVersion;
    @XmlElement(namespace = NAMESPACE)
    private @Nullable LyricsList lyricsList;
    @XmlElement(namespace = NAMESPACE)
    private @Nullable List<Extension> openSubsonicExtensions;

    private OpenSubsonicResponse() {
        this("", "");
    }

    OpenSubsonicResponse(String version, String serverVersion) {
        this.version = version;
        this.serverVersion = serverVersion;
    }

    void setLyrics(@Nullable StructuredLyrics lyrics) {
        lyricsList = new LyricsList(lyrics == null ? List.of() : List.of(lyrics));
    }

    void setExtensions(List<Extension> extensions) {
        openSubsonicExtensions = extensions;
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    static final class Extension {
        @XmlAttribute
        private String name;
        @XmlElement(namespace = NAMESPACE)
        private List<Integer> versions;

        private Extension() {
            this("", List.of());
        }

        Extension(String name, List<Integer> versions) {
            this.name = name;
            this.versions = versions;
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    static final class LyricsList {
        @XmlElement(namespace = NAMESPACE)
        private List<StructuredLyrics> structuredLyrics;

        private LyricsList() {
            this(List.of());
        }

        LyricsList(List<StructuredLyrics> structuredLyrics) {
            this.structuredLyrics = structuredLyrics;
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    static final class StructuredLyrics {
        @XmlAttribute
        private @Nullable String displayArtist;
        @XmlAttribute
        private @Nullable String displayTitle;
        @XmlAttribute
        private final String lang = "und";
        @XmlAttribute
        private @Nullable Integer offset;
        @XmlAttribute
        private boolean synced;
        @XmlElement(namespace = NAMESPACE)
        private List<Line> line;

        private StructuredLyrics() {
            this(null, null, null, false, List.of());
        }

        StructuredLyrics(@Nullable String artist, @Nullable String title, @Nullable Integer offset,
                boolean synced, List<Line> lines) {
            displayArtist = artist;
            displayTitle = title;
            this.offset = offset;
            this.synced = synced;
            line = lines;
        }
    }

    @XmlAccessorType(XmlAccessType.FIELD)
    static final class Line {
        @XmlAttribute
        private @Nullable Long start;
        @XmlValue
        private String value;

        private Line() {
            this(null, "");
        }

        Line(@Nullable Long start, String value) {
            this.start = start;
            this.value = value;
        }

        long startTime() {
            return start == null ? 0 : start;
        }
    }
}
