#include "rh_taglib.h"

#include <cstdlib>
#include <cstring>
#include <jni.h>

namespace {

constexpr int RH_TAGLIB_STATUS_FOUND = 0;
constexpr int RH_TAGLIB_STATUS_UNSUPPORTED = 1;
constexpr int RH_TAGLIB_STATUS_FAILED = 2;

jstring nullable_string(JNIEnv* env, const char* value) {
    return value == nullptr ? nullptr : env->NewStringUTF(value);
}

jbyteArray artwork_bytes(JNIEnv* env, const unsigned char* data, int size) {
    if (data == nullptr || size <= 0) return nullptr;
    jbyteArray arr = env->NewByteArray(size);
    if (arr == nullptr) {
        // OutOfMemoryError is already pending; let the caller surface it.
        return nullptr;
    }
    env->SetByteArrayRegion(arr, 0, size, reinterpret_cast<const jbyte*>(data));
    if (env->ExceptionCheck()) {
        env->DeleteLocalRef(arr);
        return nullptr;
    }
    return arr;
}

char* jni_duplicate(const char* value) {
    if (value == nullptr) return nullptr;
    auto size = std::strlen(value) + 1;
    auto* copy = static_cast<char*>(std::malloc(size));
    if (copy != nullptr) {
        std::memcpy(copy, value, size);
    }
    return copy;
}

jclass find_class(JNIEnv* env, const char* name) {
    jclass clazz = env->FindClass(name);
    if (clazz == nullptr && env->ExceptionCheck()) {
        env->ExceptionClear();
    }
    return clazz;
}

// Throws IllegalStateException so the Kotlin boundary reports a failed read
// instead of dereferencing a null result from a JNI lookup that failed.
void throw_illegal_state(JNIEnv* env, const char* message) {
    jclass clazz = env->FindClass("java/lang/IllegalStateException");
    if (clazz == nullptr) {
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        clazz = env->FindClass("java/lang/RuntimeException");
        if (clazz == nullptr) {
            if (env->ExceptionCheck()) {
                env->ExceptionClear();
            }
            return;
        }
    }
    env->ThrowNew(clazz, message);
    env->DeleteLocalRef(clazz);
}

jobject map_read_result(JNIEnv* env, RhTagLibResult result) {
    // One local frame owns result_class plus the 24 temporary strings/array, so
    // the caller never leaks refs and Android's local-ref table is not pushed
    // per metadata field.
    if (env->PushLocalFrame(32) != 0) {
        rh_taglib_free_result(result);
        throw_illegal_state(env, "TagLib read result could not be marshalled");
        return nullptr;
    }

    jclass result_class = find_class(env, "com/eterocell/rhythhaus/taglib/NativeTagLibReadResult");
    if (result_class == nullptr) {
        rh_taglib_free_result(result);
        env->PopLocalFrame(nullptr);
        throw_illegal_state(env, "NativeTagLibReadResult class is missing");
        return nullptr;
    }

    jmethodID constructor = env->GetMethodID(
        result_class,
        "<init>",
        "(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;IIIIIIIIILjava/lang/String;[BLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V"
    );
    if (constructor == nullptr) {
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        rh_taglib_free_result(result);
        env->PopLocalFrame(nullptr);
        throw_illegal_state(env, "NativeTagLibReadResult constructor signature does not match the JNI bridge");
        return nullptr;
    }

    jobject mapped_result = env->NewObject(
        result_class,
        constructor,
        static_cast<jint>(result.status),
        nullable_string(env, result.error_message),
        nullable_string(env, result.metadata.title),
        nullable_string(env, result.metadata.artist),
        nullable_string(env, result.metadata.album),
        nullable_string(env, result.metadata.album_artist),
        nullable_string(env, result.metadata.genre),
        nullable_string(env, result.metadata.comment),
        static_cast<jint>(result.metadata.year),
        static_cast<jint>(result.metadata.track),
        static_cast<jint>(result.metadata.track_total),
        static_cast<jint>(result.metadata.disc_number),
        static_cast<jint>(result.metadata.disc_total),
        static_cast<jint>(result.metadata.duration_seconds),
        static_cast<jint>(result.metadata.bitrate),
        static_cast<jint>(result.metadata.sample_rate),
        static_cast<jint>(result.metadata.channels),
        nullable_string(env, result.metadata.artwork_mime_type),
        artwork_bytes(env, result.metadata.artwork_data, result.metadata.artwork_size),
        nullable_string(env, result.metadata.replay_gain_track_gain),
        nullable_string(env, result.metadata.replay_gain_track_peak),
        nullable_string(env, result.metadata.replay_gain_album_gain),
        nullable_string(env, result.metadata.replay_gain_album_peak),
        nullable_string(env, result.metadata.lyrics)
    );

    if (mapped_result == nullptr) {
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        rh_taglib_free_result(result);
        env->PopLocalFrame(nullptr);
        throw_illegal_state(env, "NativeTagLibReadResult could not be constructed");
        return nullptr;
    }

    rh_taglib_free_result(result);
    return env->PopLocalFrame(mapped_result);
}

} // namespace

extern "C" JNIEXPORT jobject JNICALL Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readPathNative(
    JNIEnv* env,
    jobject,
    jstring path
) {
    if (path == nullptr) {
        jclass illegal_argument = find_class(env, "java/lang/IllegalArgumentException");
        if (illegal_argument != nullptr) {
            env->ThrowNew(illegal_argument, "path is required");
        }
        return nullptr;
    }

    const char* native_path = env->GetStringUTFChars(path, nullptr);
    if (native_path == nullptr) {
        return nullptr;
    }

    RhTagLibResult result = rh_taglib_read_path(native_path);
    env->ReleaseStringUTFChars(path, native_path);

    return map_read_result(env, result);
}

extern "C" JNIEXPORT jobject JNICALL Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readFdNative(
    JNIEnv* env,
    jobject,
    jint fd,
    jstring displayName
) {
    const char* native_display_name = displayName == nullptr ? nullptr : env->GetStringUTFChars(displayName, nullptr);
    if (displayName != nullptr && native_display_name == nullptr) {
        return nullptr;
    }

    RhTagLibResult result = rh_taglib_read_fd(static_cast<int>(fd), native_display_name);
    if (native_display_name != nullptr) {
        env->ReleaseStringUTFChars(displayName, native_display_name);
    }

    return map_read_result(env, result);
}

extern "C" JNIEXPORT jobject JNICALL Java_com_eterocell_rhythhaus_taglib_NativeTagLibBridge_readPropertiesNative(
    JNIEnv* env,
    jobject,
    jstring path
) {
    if (path == nullptr) {
        return nullptr;
    }

    const char* native_path = env->GetStringUTFChars(path, nullptr);
    if (native_path == nullptr) {
        return nullptr;
    }

    RhTagLibProperties props = rh_taglib_read_properties(native_path);
    env->ReleaseStringUTFChars(path, native_path);

    if (props.status != 0) {
        rh_taglib_free_properties(props);
        return nullptr;
    }

    jclass hashmap_class = find_class(env, "java/util/HashMap");
    if (hashmap_class == nullptr) {
        rh_taglib_free_properties(props);
        throw_illegal_state(env, "HashMap is unavailable while reading TagLib properties");
        return nullptr;
    }

    jmethodID init = env->GetMethodID(hashmap_class, "<init>", "()V");
    jmethodID put = env->GetMethodID(
        hashmap_class, "put",
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"
    );
    if (init == nullptr || put == nullptr) {
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        rh_taglib_free_properties(props);
        throw_illegal_state(env, "HashMap constructor or put() is unavailable");
        return nullptr;
    }

    jobject map = env->NewObject(hashmap_class, init);
    if (map == nullptr) {
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        rh_taglib_free_properties(props);
        throw_illegal_state(env, "HashMap allocation failed while reading TagLib properties");
        return nullptr;
    }

    // Bound the local-ref table: two jstrings plus the put() return value per
    // entry would otherwise exhaust Android's 512-ref capacity on large maps.
    for (int i = 0; i < props.property_count; ++i) {
        if (env->PushLocalFrame(4) != 0) {
            rh_taglib_free_properties(props);
            env->DeleteLocalRef(map);
            throw_illegal_state(env, "TagLib property marshalling ran out of JNI references");
            return nullptr;
        }
        jstring key = nullable_string(env, props.keys[i]);
        jstring value = nullable_string(env, props.values[i]);
        if (key != nullptr && value != nullptr) {
            auto ignored = static_cast<jobject>(env->CallObjectMethod(map, put, key, value));
            if (ignored != nullptr) {
                env->DeleteLocalRef(ignored);
            }
        }
        env->PopLocalFrame(nullptr);
        if (env->ExceptionCheck()) {
            break;
        }
    }

    rh_taglib_free_properties(props);
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        env->DeleteLocalRef(map);
        throw_illegal_state(env, "TagLib properties could not be converted to a map");
        return nullptr;
    }
    return map;
}

extern "C" JNIEXPORT jint JNICALL Java_com_eterocell_rhythhaus_taglib_NativeWriteBridge_writePathNative(
    JNIEnv* env,
    jobject bridgeObj,
    jstring path,
    jobject metaObj
) {
    if (path == nullptr || metaObj == nullptr) {
        return RH_TAGLIB_STATUS_FAILED;
    }

    if (env->PushLocalFrame(24) != 0) {
        return RH_TAGLIB_STATUS_FAILED;
    }

    const char* native_path = env->GetStringUTFChars(path, nullptr);
    if (native_path == nullptr) {
        env->PopLocalFrame(nullptr);
        return RH_TAGLIB_STATUS_FAILED;
    }

    jclass metaClass = env->GetObjectClass(metaObj);
    if (metaClass == nullptr) {
        if (env->ExceptionCheck()) env->ExceptionClear();
        env->ReleaseStringUTFChars(path, native_path);
        env->PopLocalFrame(nullptr);
        return RH_TAGLIB_STATUS_FAILED;
    }

    RhTagLibWriteMeta cMeta{};

    // Every getter lookup is validated once; a pending NoSuchMethodException
    // would otherwise make all later JNI calls undefined.
    auto lookup_on = [&](jclass owner, const char* name, const char* signature) -> jmethodID {
        if (owner == nullptr) return nullptr;
        jmethodID method = env->GetMethodID(owner, name, signature);
        if (method == nullptr && env->ExceptionCheck()) {
            env->ExceptionClear();
        }
        return method;
    };
    auto lookup = [&](const char* name, const char* signature) -> jmethodID {
        return lookup_on(metaClass, name, signature);
    };

    auto getStringField = [&](jmethodID method) -> char* {
        if (method == nullptr) return nullptr;
        auto jstr = static_cast<jstring>(env->CallObjectMethod(metaObj, method));
        if (jstr == nullptr) return nullptr;
        const char* utf = env->GetStringUTFChars(jstr, nullptr);
        char* copy = utf ? jni_duplicate(utf) : nullptr;
        if (utf) env->ReleaseStringUTFChars(jstr, utf);
        env->DeleteLocalRef(jstr);
        if (copy == nullptr && env->ExceptionCheck()) env->ExceptionClear();
        return copy;
    };

    jmethodID intValueMethod = nullptr;
    jclass intClass = nullptr;
    auto getIntField = [&](jmethodID method) -> jint {
        if (method == nullptr) return 0;
        auto intObj = static_cast<jobject>(env->CallObjectMethod(metaObj, method));
        if (intObj == nullptr) {
            if (env->ExceptionCheck()) env->ExceptionClear();
            return 0;
        }
        if (intValueMethod == nullptr) {
            intClass = env->FindClass("java/lang/Integer");
            if (intClass != nullptr) {
                intValueMethod = env->GetMethodID(intClass, "intValue", "()I");
            }
            if (intValueMethod == nullptr && env->ExceptionCheck()) {
                env->ExceptionClear();
            }
        }
        const jint value =
            intValueMethod != nullptr ? env->CallIntMethod(intObj, intValueMethod) : 0;
        env->DeleteLocalRef(intObj);
        if (env->ExceptionCheck()) env->ExceptionClear();
        return value;
    };

    cMeta.title        = getStringField(lookup("getTitle", "()Ljava/lang/String;"));
    cMeta.artist       = getStringField(lookup("getArtist", "()Ljava/lang/String;"));
    cMeta.album        = getStringField(lookup("getAlbum", "()Ljava/lang/String;"));
    cMeta.album_artist = getStringField(lookup("getAlbumArtist", "()Ljava/lang/String;"));
    cMeta.genre        = getStringField(lookup("getGenre", "()Ljava/lang/String;"));
    cMeta.comment      = getStringField(lookup("getComment", "()Ljava/lang/String;"));
    cMeta.year         = getIntField(lookup("getYear", "()Ljava/lang/Integer;"));
    cMeta.track        = getIntField(lookup("getTrackNumber", "()Ljava/lang/Integer;"));
    cMeta.track_total  = getIntField(lookup("getTrackTotal", "()Ljava/lang/Integer;"));
    cMeta.disc_number  = getIntField(lookup("getDiscNumber", "()Ljava/lang/Integer;"));
    cMeta.disc_total   = getIntField(lookup("getDiscTotal", "()Ljava/lang/Integer;"));

    jmethodID propsMethod = lookup("getProperties", "()Ljava/util/Map;");
    if (propsMethod != nullptr) {
        auto propsObj = static_cast<jobject>(env->CallObjectMethod(metaObj, propsMethod));
        if (propsObj != nullptr) {
            jclass mapClass = env->GetObjectClass(propsObj);
            jmethodID entrySet =
                lookup_on(mapClass, "entrySet", "()Ljava/util/Set;");
            if (entrySet != nullptr) {
                auto entrySetObj = static_cast<jobject>(env->CallObjectMethod(propsObj, entrySet));
                if (entrySetObj != nullptr) {
                    jclass setClass = env->GetObjectClass(entrySetObj);
                    jmethodID toArray =
                        lookup_on(setClass, "toArray", "()[Ljava/lang/Object;");
                    auto arrayObj = toArray != nullptr
                        ? static_cast<jobjectArray>(env->CallObjectMethod(entrySetObj, toArray))
                        : nullptr;
                    if (arrayObj != nullptr) {
                        const jint count = env->GetArrayLength(arrayObj);
                        auto* keys = static_cast<char**>(std::calloc(count, sizeof(char*)));
                        auto* values = static_cast<char**>(std::calloc(count, sizeof(char*)));
                        if (keys != nullptr && values != nullptr) {
                            cMeta.property_keys = keys;
                            cMeta.property_values = values;
                            cMeta.property_count = count;

                            jclass entryClass = find_class(env, "java/util/Map$Entry");
                            jmethodID getKey =
                                lookup_on(entryClass, "getKey", "()Ljava/lang/Object;");
                            jmethodID getValue =
                                lookup_on(entryClass, "getValue", "()Ljava/lang/Object;");

                            for (jint i = 0; i < count; ++i) {
                                if (getKey == nullptr || getValue == nullptr) break;
                                if (env->PushLocalFrame(4) != 0) break;
                                auto entry = static_cast<jobject>(env->GetObjectArrayElement(arrayObj, i));
                                auto keyObj = entry != nullptr
                                    ? static_cast<jstring>(env->CallObjectMethod(entry, getKey))
                                    : nullptr;
                                auto valueObj = entry != nullptr
                                    ? static_cast<jstring>(env->CallObjectMethod(entry, getValue))
                                    : nullptr;
                                if (keyObj != nullptr) {
                                    const char* keyUtf = env->GetStringUTFChars(keyObj, nullptr);
                                    keys[i] = keyUtf ? jni_duplicate(keyUtf) : nullptr;
                                    if (keyUtf) env->ReleaseStringUTFChars(keyObj, keyUtf);
                                }
                                if (valueObj != nullptr) {
                                    const char* valUtf = env->GetStringUTFChars(valueObj, nullptr);
                                    values[i] = valUtf ? jni_duplicate(valUtf) : nullptr;
                                    if (valUtf) env->ReleaseStringUTFChars(valueObj, valUtf);
                                }
                                env->PopLocalFrame(nullptr);
                                if (env->ExceptionCheck()) {
                                    env->ExceptionClear();
                                    break;
                                }
                            }
                        } else {
                            // Keep property_count consistent with the arrays.
                            std::free(keys);
                            std::free(values);
                        }
                    }
                }
            }
        }
    }

    char* errorMsg = nullptr;
    const int status = rh_taglib_write_path(native_path, &cMeta, &errorMsg);
    env->ReleaseStringUTFChars(path, native_path);

    if (errorMsg != nullptr && bridgeObj != nullptr) {
        jclass bridgeClass = env->GetObjectClass(bridgeObj);
        if (bridgeClass != nullptr) {
            jfieldID lastErrorField =
                env->GetFieldID(bridgeClass, "lastError", "Ljava/lang/String;");
            if (lastErrorField != nullptr) {
                jstring errorStr = env->NewStringUTF(errorMsg);
                if (errorStr != nullptr) {
                    env->SetObjectField(bridgeObj, lastErrorField, errorStr);
                    env->DeleteLocalRef(errorStr);
                }
            }
            if (env->ExceptionCheck()) {
                // lastError is best-effort diagnostics; never fail the write for it.
                env->ExceptionClear();
            }
            env->DeleteLocalRef(bridgeClass);
        } else if (env->ExceptionCheck()) {
            env->ExceptionClear();
        }
    }
    std::free(errorMsg);

    rh_taglib_free_write_meta(&cMeta);
    env->PopLocalFrame(nullptr);
    return status;
}
