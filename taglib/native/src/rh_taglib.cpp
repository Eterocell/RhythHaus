#include "rh_taglib.h"

#include <cstddef>
#include <cstdlib>
#include <cstring>
#include <string>

#ifdef RH_TAGLIB_HAS_TAGLIB
#include <audioproperties.h>
#include <fileref.h>
#include <tag.h>
#include <tstring.h>
#include <tpropertymap.h>
#include <tfilestream.h>

#include <ape/apefile.h>
#include <ape/apetag.h>
#include <flac/flacfile.h>
#include <flac/flacpicture.h>
#include <mpeg/id3v2/id3v2tag.h>
#include <mpeg/id3v2/frames/textidentificationframe.h>
#include <mpeg/id3v2/frames/attachedpictureframe.h>
#include <mpeg/mpegfile.h>
#include <mp4/mp4file.h>
#include <mp4/mp4tag.h>
#include <mp4/mp4item.h>
#include <mp4/mp4coverart.h>
#include <ogg/flac/oggflacfile.h>
#include <ogg/opus/opusfile.h>
#include <ogg/speex/speexfile.h>
#include <ogg/vorbis/vorbisfile.h>
#include <ogg/xiphcomment.h>

#include <unistd.h>
#endif

namespace {

constexpr int RH_TAGLIB_STATUS_FOUND = 0;
constexpr int RH_TAGLIB_STATUS_UNSUPPORTED = 1;
constexpr int RH_TAGLIB_STATUS_FAILED = 2;
constexpr std::size_t RH_TAGLIB_MAX_LYRICS_BYTES = 512 * 1024;

char* rh_taglib_duplicate(const char* value) {
    if (value == nullptr) {
        return nullptr;
    }

    const auto size = std::strlen(value) + 1;
    auto* copy = static_cast<char*>(std::malloc(size));
    if (copy == nullptr) {
        return nullptr;
    }

    std::memcpy(copy, value, size);
    return copy;
}

RhTagLibMetadata rh_taglib_empty_metadata() {
    RhTagLibMetadata metadata{};
    return metadata;
}

RhTagLibResult rh_taglib_result(int status, const char* message) {
    RhTagLibResult result{};
    result.status = status;
    result.error_message = rh_taglib_duplicate(message);
    result.metadata = rh_taglib_empty_metadata();
    return result;
}

#ifdef RH_TAGLIB_HAS_TAGLIB
char* rh_taglib_duplicate_tag_string(const TagLib::String& value) {
    if (value.isEmpty()) {
        return nullptr;
    }

    return rh_taglib_duplicate(value.to8Bit(true).c_str());
}

char* rh_replay_gain_property(const TagLib::PropertyMap& properties, const TagLib::String& key) {
    const auto property = properties.find(key);
    if (property == properties.end() || property->second.isEmpty()) {
        return nullptr;
    }
    return rh_taglib_duplicate_tag_string(property->second.front());
}

// FLAC::File::tag() returns a TagUnion, not the XiphComment that stores
// ALBUMARTIST/TRACKNUMBER, so a plain dynamic_cast from tag() never matches.
// Resolve the comment through the format-specific accessor instead.
TagLib::Ogg::XiphComment* rh_xiph_comment(TagLib::File* file, bool create) {
    if (file == nullptr) {
        return nullptr;
    }
    if (auto* flac_file = dynamic_cast<TagLib::FLAC::File*>(file)) {
        return flac_file->xiphComment(create);
    }
    if (auto* vorbis_file = dynamic_cast<TagLib::Vorbis::File*>(file)) {
        return vorbis_file->tag();
    }
    if (auto* opus_file = dynamic_cast<TagLib::Ogg::Opus::File*>(file)) {
        return opus_file->tag();
    }
    if (auto* speex_file = dynamic_cast<TagLib::Ogg::Speex::File*>(file)) {
        return speex_file->tag();
    }
    if (auto* ogg_flac_file = dynamic_cast<TagLib::Ogg::FLAC::File*>(file)) {
        return ogg_flac_file->tag();
    }
    return dynamic_cast<TagLib::Ogg::XiphComment*>(file->tag());
}

// Attaches a copy of the artwork payload only when the allocation succeeded, so
// artwork_size > 0 always implies artwork_data != nullptr for every consumer
// (JNI NewByteArray, Kotlin/Native readBytes).
void rh_set_artwork(RhTagLibMetadata& metadata, const TagLib::ByteVector& bytes,
                    const TagLib::String& mime_type) {
    metadata.artwork_size = 0;
    metadata.artwork_data = nullptr;
    if (bytes.isEmpty()) {
        return;
    }
    auto* data = static_cast<unsigned char*>(std::malloc(bytes.size()));
    if (data == nullptr) {
        return;
    }
    std::memcpy(data, bytes.data(), bytes.size());
    metadata.artwork_data = data;
    metadata.artwork_size = bytes.size();
    metadata.artwork_mime_type = rh_taglib_duplicate(mime_type.to8Bit(true).c_str());
}

void rh_extract_replay_gain(RhTagLibMetadata& metadata, TagLib::FileRef& file) {
    static const TagLib::String track_gain_key("REPLAYGAIN_TRACK_GAIN");
    static const TagLib::String track_peak_key("REPLAYGAIN_TRACK_PEAK");
    static const TagLib::String album_gain_key("REPLAYGAIN_ALBUM_GAIN");
    static const TagLib::String album_peak_key("REPLAYGAIN_ALBUM_PEAK");
    const auto properties = file.file()->properties();
    metadata.replay_gain_track_gain = rh_replay_gain_property(properties, track_gain_key);
    metadata.replay_gain_track_peak = rh_replay_gain_property(properties, track_peak_key);
    metadata.replay_gain_album_gain = rh_replay_gain_property(properties, album_gain_key);
    metadata.replay_gain_album_peak = rh_replay_gain_property(properties, album_peak_key);

    if (metadata.replay_gain_track_gain != nullptr && metadata.replay_gain_track_peak != nullptr &&
        metadata.replay_gain_album_gain != nullptr && metadata.replay_gain_album_peak != nullptr) {
        return;
    }
    if (auto* mpeg_file = dynamic_cast<TagLib::MPEG::File*>(file.file())) {
        if (auto* ape_tag = mpeg_file->APETag()) {
            // MPEG properties expose only the first non-empty tag (normally ID3v2).
            // Fill missing ReplayGain values without replacing primary or display tags.
            const auto ape_properties = ape_tag->properties();
            if (metadata.replay_gain_track_gain == nullptr) {
                metadata.replay_gain_track_gain = rh_replay_gain_property(ape_properties, track_gain_key);
            }
            if (metadata.replay_gain_track_peak == nullptr) {
                metadata.replay_gain_track_peak = rh_replay_gain_property(ape_properties, track_peak_key);
            }
            if (metadata.replay_gain_album_gain == nullptr) {
                metadata.replay_gain_album_gain = rh_replay_gain_property(ape_properties, album_gain_key);
            }
            if (metadata.replay_gain_album_peak == nullptr) {
                metadata.replay_gain_album_peak = rh_replay_gain_property(ape_properties, album_peak_key);
            }
        }
    }
}

void rh_extract_album_artist(RhTagLibMetadata& metadata, TagLib::FileRef& fileRef) {
    if (auto* mpegFile = dynamic_cast<TagLib::MPEG::File*>(fileRef.file())) {
        if (auto* id3v2Tag = mpegFile->ID3v2Tag()) {
            const auto& frameList = id3v2Tag->frameList("TPE2");
            if (!frameList.isEmpty()) {
                metadata.album_artist = rh_taglib_duplicate(frameList.front()->toString().to8Bit(true).c_str());
            }
        }
        return;
    }
    if (auto* apeFile = dynamic_cast<TagLib::APE::File*>(fileRef.file())) {
        if (auto* apeTag = apeFile->APETag()) {
            const auto& items = apeTag->itemListMap();
            for (const auto& [key, item] : items) {
                // APE stores every key upper-cased, so compare case-insensitively.
                const auto upper_key = key.upper();
                if (upper_key == "ALBUM ARTIST" || upper_key == "ALBUMARTIST") {
                    metadata.album_artist = rh_taglib_duplicate(item.toString().to8Bit(true).c_str());
                    break;
                }
            }
        }
        return;
    }
    auto* xiphComment = rh_xiph_comment(fileRef.file(), false);
    if (xiphComment != nullptr) {
        const auto& fieldList = xiphComment->fieldListMap()["ALBUMARTIST"];
        if (!fieldList.isEmpty()) {
            metadata.album_artist = rh_taglib_duplicate(fieldList.front().to8Bit(true).c_str());
        }
        return;
    }
    if (auto* mp4File = dynamic_cast<TagLib::MP4::File*>(fileRef.file())) {
        if (auto* mp4Tag = dynamic_cast<TagLib::MP4::Tag*>(mp4File->tag())) {
            if (mp4Tag->contains("aART")) {
                metadata.album_artist = rh_taglib_duplicate(
                    mp4Tag->item("aART").toStringList().toString(", ").to8Bit(true).c_str()
                );
            }
        }
    }
}

void rh_extract_disc_track_totals(RhTagLibMetadata& metadata, TagLib::FileRef& fileRef) {
    if (auto* mpegFile = dynamic_cast<TagLib::MPEG::File*>(fileRef.file())) {
        if (auto* id3v2Tag = mpegFile->ID3v2Tag()) {
            const auto& trckFrame = id3v2Tag->frameList("TRCK");
            if (!trckFrame.isEmpty()) {
                const auto value = trckFrame.front()->toString();
                const auto parts = value.split('/');
                metadata.track = parts.front().toInt();
                if (parts.size() > 1) {
                    metadata.track_total = parts.back().toInt();
                }
            }
            const auto& tposFrame = id3v2Tag->frameList("TPOS");
            if (!tposFrame.isEmpty()) {
                const auto parts = tposFrame.front()->toString().split('/');
                metadata.disc_number = parts.front().toInt();
                if (parts.size() > 1) {
                    metadata.disc_total = parts.back().toInt();
                }
            }
        }
        return;
    }
    if (auto* apeFile = dynamic_cast<TagLib::APE::File*>(fileRef.file())) {
        if (auto* apeTag = apeFile->APETag()) {
            for (const auto& [key, item] : apeTag->itemListMap()) {
                const auto upper_key = key.upper();
                if (upper_key == "TRACK" && metadata.track_total == 0) {
                    const auto parts = item.toString().split('/');
                    if (parts.size() > 1) {
                        metadata.track_total = parts.back().toInt();
                    }
                }
                if (upper_key == "DISC" && metadata.disc_number == 0) {
                    const auto parts = item.toString().split('/');
                    metadata.disc_number = parts.front().toInt();
                    if (parts.size() > 1) {
                        metadata.disc_total = parts.back().toInt();
                    }
                }
            }
        }
        return;
    }
    auto* xiphComment = rh_xiph_comment(fileRef.file(), false);
    if (xiphComment != nullptr) {
        const auto& trackField = xiphComment->fieldListMap()["TRACKNUMBER"];
        if (!trackField.isEmpty()) {
            auto parts = trackField.front().split('/');
            if (parts.size() > 1) {
                metadata.track_total = parts.back().toInt();
            }
        }
        const auto& discField = xiphComment->fieldListMap()["DISCNUMBER"];
        if (!discField.isEmpty()) {
            auto parts = discField.front().split('/');
            metadata.disc_number = parts.front().toInt();
            if (parts.size() > 1) {
                metadata.disc_total = parts.back().toInt();
            }
        }
        return;
    }
    if (auto* mp4File = dynamic_cast<TagLib::MP4::File*>(fileRef.file())) {
        if (auto* mp4Tag = dynamic_cast<TagLib::MP4::Tag*>(mp4File->tag())) {
            if (mp4Tag->contains("trkn")) {
                const auto& trkn = mp4Tag->item("trkn").toIntPair();
                metadata.track = trkn.first;
                metadata.track_total = trkn.second;
            }
            if (mp4Tag->contains("disk")) {
                const auto& disk = mp4Tag->item("disk").toIntPair();
                metadata.disc_number = disk.first;
                metadata.disc_total = disk.second;
            }
        }
    }
}

void rh_extract_artwork(RhTagLibMetadata& metadata, TagLib::FileRef& fileRef) {
    if (auto* mpegFile = dynamic_cast<TagLib::MPEG::File*>(fileRef.file())) {
        if (auto* id3v2Tag = mpegFile->ID3v2Tag()) {
            const auto& frameList = id3v2Tag->frameList("APIC");
            if (!frameList.isEmpty()) {
                auto* apic = dynamic_cast<TagLib::ID3v2::AttachedPictureFrame*>(frameList.front());
                if (apic) {
                    rh_set_artwork(metadata, apic->picture(), apic->mimeType());
                    return;
                }
            }
        }
        return;
    }
    if (auto* flacFile = dynamic_cast<TagLib::FLAC::File*>(fileRef.file())) {
        // Ogg::FLAC::File is a different type and has no picture list, so only
        // the native FLAC file exposes embedded pictures.
        if (!flacFile->pictureList().isEmpty()) {
            const auto* pic = flacFile->pictureList().front();
            rh_set_artwork(metadata, pic->data(), pic->mimeType());
            return;
        }
    }
    if (auto* mp4File = dynamic_cast<TagLib::MP4::File*>(fileRef.file())) {
        auto* mp4Tag = dynamic_cast<TagLib::MP4::Tag*>(mp4File->tag());
        if (mp4Tag && mp4Tag->contains("covr")) {
            const auto& coverList = mp4Tag->item("covr").toCoverArtList();
            if (!coverList.isEmpty()) {
                rh_set_artwork(metadata, coverList.front().data(), "image/jpeg");
            }
        }
    }
}

// --- Write helpers ---

bool rh_is_positive(int value) { return value > 0; }

void rh_set_tag_string(TagLib::Tag* tag, const char* value,
                       void (TagLib::Tag::*setter)(const TagLib::String&)) {
    if (value != nullptr && value[0] != '\0') {
        (tag->*setter)(TagLib::String(value, TagLib::String::UTF8));
    }
}

// TagUnion setters only reach tags that already exist, so a file whose
// format-specific tag was stripped would report success without persisting
// anything. Create the writable tag up front for formats where it can be
// absent (MP4::File always owns a Tag).
void rh_ensure_writable_tag(TagLib::FileRef& file) {
    auto* target = file.file();
    if (target == nullptr) {
        return;
    }
    if (auto* mpeg_file = dynamic_cast<TagLib::MPEG::File*>(target)) {
        mpeg_file->ID3v2Tag(true);
    } else if (auto* ape_file = dynamic_cast<TagLib::APE::File*>(target)) {
        ape_file->APETag(true);
    }
}

// Replaces every existing frame with \a frame_id by one frame holding \a value.
// Appending without removing left a duplicate (empty) frame per write, and the
// value was then applied to the oldest frame, so reads returned stale text.
void rh_set_text_frame(TagLib::ID3v2::Tag* tag, const char* frame_id,
                       const TagLib::String& value) {
    const auto existing = tag->frameList(frame_id);
    for (auto* frame : existing) {
        tag->removeFrame(frame);
    }
    auto* frame =
        new TagLib::ID3v2::TextIdentificationFrame(frame_id, TagLib::String::UTF8);
    frame->setText(value);
    tag->addFrame(frame);
}

void rh_write_album_artist(TagLib::FileRef& file, const char* value) {
    if (value == nullptr || value[0] == '\0') return;
    const auto str = TagLib::String(value, TagLib::String::UTF8);

    if (auto* mpegFile = dynamic_cast<TagLib::MPEG::File*>(file.file())) {
        if (auto* id3v2Tag = mpegFile->ID3v2Tag(true)) {
            rh_set_text_frame(id3v2Tag, "TPE2", str);
        }
        return;
    }
    if (auto* xiphComment = rh_xiph_comment(file.file(), true)) {
        xiphComment->addField("ALBUMARTIST", str, true);
        return;
    }
    if (auto* mp4File = dynamic_cast<TagLib::MP4::File*>(file.file())) {
        if (auto* mp4Tag = mp4File->tag()) {
            mp4Tag->setItem("aART", TagLib::StringList(str));
        }
        return;
    }
    if (auto* apeFile = dynamic_cast<TagLib::APE::File*>(file.file())) {
        if (auto* apeTag = apeFile->APETag(true)) {
            apeTag->setItem("ALBUMARTIST", TagLib::APE::Item("ALBUMARTIST", str));
        }
    }
}

void rh_write_disc_track(TagLib::FileRef& file, int track, int trackTotal,
                         int discNumber, int discTotal) {
    if (auto* mpegFile = dynamic_cast<TagLib::MPEG::File*>(file.file())) {
        if (auto* id3v2Tag = mpegFile->ID3v2Tag(true)) {
            if (track > 0) {
                TagLib::String trck;
                trck += TagLib::String::number(track);
                if (trackTotal > 0) { trck += "/"; trck += TagLib::String::number(trackTotal); }
                rh_set_text_frame(id3v2Tag, "TRCK", trck);
            }
            if (discNumber > 0) {
                TagLib::String tpos;
                tpos += TagLib::String::number(discNumber);
                if (discTotal > 0) { tpos += "/"; tpos += TagLib::String::number(discTotal); }
                rh_set_text_frame(id3v2Tag, "TPOS", tpos);
            }
        }
        return;
    }
    if (auto* xiphComment = rh_xiph_comment(file.file(), true)) {
        if (track > 0) {
            TagLib::String val = TagLib::String::number(track);
            if (trackTotal > 0) { val += "/"; val += TagLib::String::number(trackTotal); }
            xiphComment->addField("TRACKNUMBER", val, true);
        }
        if (discNumber > 0) {
            TagLib::String val = TagLib::String::number(discNumber);
            if (discTotal > 0) { val += "/"; val += TagLib::String::number(discTotal); }
            xiphComment->addField("DISCNUMBER", val, true);
        }
        return;
    }
    if (auto* mp4File = dynamic_cast<TagLib::MP4::File*>(file.file())) {
        auto* mp4Tag = mp4File->tag();
        if (mp4Tag == nullptr) {
            return;
        }
        if (track > 0) mp4Tag->setItem("trkn", TagLib::MP4::Item(track, trackTotal > 0 ? trackTotal : 0));
        if (discNumber > 0) mp4Tag->setItem("disk", TagLib::MP4::Item(discNumber, discTotal > 0 ? discTotal : 0));
        return;
    }
    if (auto* apeFile = dynamic_cast<TagLib::APE::File*>(file.file())) {
        auto* apeTag = apeFile->APETag(true);
        if (apeTag == nullptr) {
            return;
        }
        if (track > 0) {
            TagLib::String val = TagLib::String::number(track);
            if (trackTotal > 0) { val += "/"; val += TagLib::String::number(trackTotal); }
            apeTag->setItem("TRACK", TagLib::APE::Item("TRACK", val));
        }
        if (discNumber > 0) {
            TagLib::String val = TagLib::String::number(discNumber);
            if (discTotal > 0) { val += "/"; val += TagLib::String::number(discTotal); }
            apeTag->setItem("DISC", TagLib::APE::Item("DISC", val));
        }
    }
}


RhTagLibResult rh_taglib_read_file_ref(TagLib::FileRef& file) {
    if (file.isNull()) {
        return rh_taglib_result(RH_TAGLIB_STATUS_UNSUPPORTED, "TagLib could not open this audio stream");
    }

    RhTagLibResult result{};
    result.status = RH_TAGLIB_STATUS_FOUND;
    result.error_message = nullptr;
    result.metadata = rh_taglib_empty_metadata();

    if (auto* tag = file.tag()) {
        result.metadata.title = rh_taglib_duplicate_tag_string(tag->title());
        result.metadata.artist = rh_taglib_duplicate_tag_string(tag->artist());
        result.metadata.album = rh_taglib_duplicate_tag_string(tag->album());
        result.metadata.genre = rh_taglib_duplicate_tag_string(tag->genre());
        result.metadata.comment = rh_taglib_duplicate_tag_string(tag->comment());
        result.metadata.year = static_cast<int>(tag->year());
        result.metadata.track = static_cast<int>(tag->track());
    }

    static const TagLib::String lyrics_key("LYRICS");
    const auto tag_properties = file.file()->properties();
    const auto lyrics = tag_properties.find(lyrics_key);
    if (lyrics != tag_properties.end() && !lyrics->second.isEmpty()) {
        const auto value = lyrics->second.front().to8Bit(true);
        if (value.size() <= RH_TAGLIB_MAX_LYRICS_BYTES) {
            result.metadata.lyrics = rh_taglib_duplicate(value.c_str());
        }
    }

    if (auto* properties = file.audioProperties()) {
        result.metadata.duration_seconds = properties->lengthInSeconds();
        result.metadata.bitrate = properties->bitrate();
        result.metadata.sample_rate = properties->sampleRate();
        result.metadata.channels = properties->channels();
    }

    rh_extract_album_artist(result.metadata, file);
    rh_extract_disc_track_totals(result.metadata, file);
    rh_extract_artwork(result.metadata, file);
    rh_extract_replay_gain(result.metadata, file);

    return result;
}

#endif // RH_TAGLIB_HAS_TAGLIB

} // namespace

extern "C" RhTagLibResult rh_taglib_read_path(const char* path) {
    if (path == nullptr || path[0] == '\0') {
        return rh_taglib_result(RH_TAGLIB_STATUS_FAILED, "Path is required");
    }

#ifndef RH_TAGLIB_HAS_TAGLIB
    return rh_taglib_result(
        RH_TAGLIB_STATUS_UNSUPPORTED,
        "Native TagLib library was not found at build time; rebuild rhythhaus_taglib with TagLib available"
    );
#else
    try {
        TagLib::FileRef file(path);
        return rh_taglib_read_file_ref(file);
    } catch (...) {
        return rh_taglib_result(RH_TAGLIB_STATUS_FAILED, "TagLib failed while reading metadata");
    }
#endif
}

extern "C" RhTagLibResult rh_taglib_read_fd(int fd, const char* display_name) {
    if (fd < 0) {
        return rh_taglib_result(RH_TAGLIB_STATUS_FAILED, "File descriptor is required");
    }

#ifndef RH_TAGLIB_HAS_TAGLIB
    return rh_taglib_result(
        RH_TAGLIB_STATUS_UNSUPPORTED,
        "Native TagLib library was not found at build time; rebuild rhythhaus_taglib with TagLib available"
    );
#else
    try {
        const int owned_fd = dup(fd);
        if (owned_fd < 0) {
            return rh_taglib_result(RH_TAGLIB_STATUS_FAILED, "Could not duplicate file descriptor for TagLib");
        }

        (void)display_name;
        TagLib::FileStream stream(owned_fd, true);
        if (!stream.isOpen()) {
            // FileStream only closes descriptors it opened, so release ours.
            close(owned_fd);
            return rh_taglib_result(RH_TAGLIB_STATUS_UNSUPPORTED, "TagLib could not open this file descriptor");
        }

        TagLib::FileRef file(&stream);
        return rh_taglib_read_file_ref(file);
    } catch (...) {
        return rh_taglib_result(RH_TAGLIB_STATUS_FAILED, "TagLib failed while reading metadata from file descriptor");
    }
#endif
}

extern "C" void rh_taglib_free_result(RhTagLibResult result) {
    std::free(result.error_message);
    std::free(result.metadata.title);
    std::free(result.metadata.artist);
    std::free(result.metadata.album);
    std::free(result.metadata.album_artist);
    std::free(result.metadata.genre);
    std::free(result.metadata.comment);
    std::free(result.metadata.lyrics);
    std::free(result.metadata.artwork_mime_type);
    std::free(result.metadata.artwork_data);
    std::free(result.metadata.replay_gain_track_gain);
    std::free(result.metadata.replay_gain_track_peak);
    std::free(result.metadata.replay_gain_album_gain);
    std::free(result.metadata.replay_gain_album_peak);
}

extern "C" RhTagLibProperties rh_taglib_read_properties(const char* path) {
    RhTagLibProperties props{};
    props.status = RH_TAGLIB_STATUS_FAILED;
    if (path == nullptr || path[0] == '\0') {
        props.error_message = rh_taglib_duplicate("Path is required");
        return props;
    }

#ifndef RH_TAGLIB_HAS_TAGLIB
    props.status = RH_TAGLIB_STATUS_UNSUPPORTED;
    props.error_message = rh_taglib_duplicate(
        "Native TagLib library was not found at build time"
    );
    return props;
#else
    try {
        TagLib::FileRef file(path);
        if (file.isNull()) {
            props.status = RH_TAGLIB_STATUS_UNSUPPORTED;
            props.error_message = rh_taglib_duplicate("TagLib could not open this file path");
            return props;
        }

        const auto propertyMap = file.file()->properties();

        props.keys = static_cast<char**>(std::calloc(propertyMap.size(), sizeof(char*)));
        props.values = static_cast<char**>(std::calloc(propertyMap.size(), sizeof(char*)));
        if ((props.keys == nullptr || props.values == nullptr) && !propertyMap.isEmpty()) {
            std::free(props.keys);
            std::free(props.values);
            props.keys = nullptr;
            props.values = nullptr;
            props.status = RH_TAGLIB_STATUS_FAILED;
            props.error_message = rh_taglib_duplicate("Out of memory while reading properties");
            return props;
        }

        int index = 0;
        for (const auto& entry : propertyMap) {
            props.keys[index] = rh_taglib_duplicate(entry.first.to8Bit(true).c_str());
            props.values[index] = rh_taglib_duplicate(
                entry.second.toString(", ").to8Bit(true).c_str()
            );
            if (props.keys[index] == nullptr || props.values[index] == nullptr) {
                props.property_count = index;
                rh_taglib_free_properties(props);
                RhTagLibProperties failed{};
                failed.status = RH_TAGLIB_STATUS_FAILED;
                failed.error_message = rh_taglib_duplicate("Out of memory while reading properties");
                return failed;
            }
            ++index;
        }
        props.status = RH_TAGLIB_STATUS_FOUND;
        props.property_count = index;

        return props;
    } catch (...) {
        props.status = RH_TAGLIB_STATUS_FAILED;
        props.error_message = rh_taglib_duplicate("TagLib failed while reading properties");
        return props;
    }
#endif
}

extern "C" void rh_taglib_free_properties(RhTagLibProperties properties) {
    std::free(properties.error_message);
    if (properties.keys != nullptr && properties.values != nullptr) {
        for (int i = 0; i < properties.property_count; ++i) {
            std::free(properties.keys[i]);
            std::free(properties.values[i]);
        }
    }
    std::free(properties.keys);
    std::free(properties.values);
}

extern "C" int rh_taglib_write_path(const char* path, const RhTagLibWriteMeta* meta, char** error_out) {
    if (path == nullptr || path[0] == '\0') {
        if (error_out) *error_out = rh_taglib_duplicate("Path is required");
        return RH_TAGLIB_STATUS_FAILED;
    }
    if (meta == nullptr) {
        if (error_out) *error_out = rh_taglib_duplicate("Metadata is required");
        return RH_TAGLIB_STATUS_FAILED;
    }

#ifndef RH_TAGLIB_HAS_TAGLIB
    if (error_out) *error_out = rh_taglib_duplicate("TagLib not available at build time");
    return RH_TAGLIB_STATUS_UNSUPPORTED;
#else
    try {
        TagLib::FileRef file(path);
        if (file.isNull()) {
            if (error_out) *error_out = rh_taglib_duplicate("TagLib could not open file for writing");
            return RH_TAGLIB_STATUS_UNSUPPORTED;
        }

        // Must happen before file.tag(): MPEG/APE expose a TagUnion whose
        // setters silently no-op when the format-specific tag is absent.
        rh_ensure_writable_tag(file);

        auto* tag = file.tag();
        if (tag == nullptr) {
            if (error_out) *error_out = rh_taglib_duplicate("File has no tag interface");
            return RH_TAGLIB_STATUS_UNSUPPORTED;
        }

        rh_set_tag_string(tag, meta->title, &TagLib::Tag::setTitle);
        rh_set_tag_string(tag, meta->artist, &TagLib::Tag::setArtist);
        rh_set_tag_string(tag, meta->album, &TagLib::Tag::setAlbum);
        rh_set_tag_string(tag, meta->genre, &TagLib::Tag::setGenre);
        rh_set_tag_string(tag, meta->comment, &TagLib::Tag::setComment);
        if (meta->year > 0) tag->setYear(static_cast<unsigned int>(meta->year));
        if (meta->track > 0) tag->setTrack(static_cast<unsigned int>(meta->track));

        rh_write_album_artist(file, meta->album_artist);
        rh_write_disc_track(file, meta->track, meta->track_total,
                            meta->disc_number, meta->disc_total);

        if (meta->property_count > 0 && meta->property_keys != nullptr && meta->property_values != nullptr) {
            TagLib::PropertyMap props;
            for (int i = 0; i < meta->property_count; ++i) {
                if (meta->property_keys[i] != nullptr && meta->property_values[i] != nullptr) {
                    TagLib::String key(meta->property_keys[i], TagLib::String::UTF8);
                    TagLib::String value(meta->property_values[i], TagLib::String::UTF8);
                    const auto parts = value.split(", ");
                    for (const auto& part : parts) {
                        props[key].append(part);
                    }
                }
            }
            if (!props.isEmpty()) {
                file.file()->setProperties(props);
            }
        }

        if (!file.save()) {
            if (error_out) *error_out = rh_taglib_duplicate("TagLib failed to save file");
            return RH_TAGLIB_STATUS_FAILED;
        }

        if (error_out) *error_out = nullptr;
        return RH_TAGLIB_STATUS_FOUND;

    } catch (...) {
        if (error_out) *error_out = rh_taglib_duplicate("TagLib threw an exception while writing");
        return RH_TAGLIB_STATUS_FAILED;
    }
#endif
}

extern "C" void rh_taglib_free_write_meta(RhTagLibWriteMeta* meta) {
    if (meta == nullptr) return;
    std::free(meta->title);
    std::free(meta->artist);
    std::free(meta->album);
    std::free(meta->album_artist);
    std::free(meta->genre);
    std::free(meta->comment);
    for (int i = 0; i < meta->property_count; ++i) {
        std::free(meta->property_keys[i]);
        std::free(meta->property_values[i]);
    }
    std::free(meta->property_keys);
    std::free(meta->property_values);
}
