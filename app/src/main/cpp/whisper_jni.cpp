#include <jni.h>
#include <android/log.h>

#include <string>

#include "ggml-backend.h"
#include "whisper.h"

#define LOG_TAG "DappleWhisper"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

std::string to_std_string(JNIEnv *env, jstring value) {
    const char *chars = env->GetStringUTFChars(value, nullptr);
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

}  // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_varunaditya27_dapple_data_transcription_WhisperNative_nInit(
        JNIEnv *env, jclass, jstring model_path, jstring native_lib_dir) {
    ggml_backend_load_all_from_path(to_std_string(env, native_lib_dir).c_str());
    LOGI("%s", whisper_print_system_info());

    whisper_context_params params = whisper_context_default_params();
    params.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(to_std_string(env, model_path).c_str(), params);
    if (ctx == nullptr) LOGE("Could not load the model");
    return reinterpret_cast<jlong>(ctx);
}

// Returns the transcript as UTF-8 bytes, or null on failure. Bytes, not a jstring: the model can emit
// partial multi-byte sequences, which NewStringUTF does not accept.
JNIEXPORT jbyteArray JNICALL
Java_com_varunaditya27_dapple_data_transcription_WhisperNative_nTranscribe(
        JNIEnv *env, jclass, jlong handle, jobject samples, jint sample_count, jint threads) {
    auto *ctx = reinterpret_cast<whisper_context *>(handle);
    auto *data = static_cast<const float *>(env->GetDirectBufferAddress(samples));
    if (ctx == nullptr || data == nullptr) return nullptr;

    whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
    params.n_threads = threads;
    params.language = "en";
    params.translate = false;
    params.no_context = true;
    params.print_progress = false;
    params.print_realtime = false;
    params.print_special = false;
    params.print_timestamps = false;

    if (whisper_full(ctx, params, data, sample_count) != 0) {
        LOGE("whisper_full failed");
        return nullptr;
    }

    std::string text;
    const int segments = whisper_full_n_segments(ctx);
    for (int i = 0; i < segments; i++) text += whisper_full_get_segment_text(ctx, i);

    jbyteArray result = env->NewByteArray(static_cast<jsize>(text.size()));
    env->SetByteArrayRegion(result, 0, static_cast<jsize>(text.size()), reinterpret_cast<const jbyte *>(text.data()));
    return result;
}

JNIEXPORT void JNICALL
Java_com_varunaditya27_dapple_data_transcription_WhisperNative_nFree(JNIEnv *, jclass, jlong handle) {
    whisper_free(reinterpret_cast<whisper_context *>(handle));
}

}  // extern "C"
