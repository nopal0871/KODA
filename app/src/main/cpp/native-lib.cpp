#include <jni.h>

#include <vector>

#include "engine/oboe_sink.h"

namespace {
koda::OboeSink& sink() {
    static koda::OboeSink instance;
    return instance;
}
}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_koda_daw_NativeEngine_status(JNIEnv* env, jobject /* thiz */) {
    return env->NewStringUTF("C++ native bridge loaded");
}

JNIEXPORT jboolean JNICALL
Java_com_koda_daw_NativeEngine_start(JNIEnv* /* env */, jobject /* thiz */) {
    return sink().start() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_stop(JNIEnv* /* env */, jobject /* thiz */) {
    sink().stop();
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_noteOn(JNIEnv* /* env */, jobject /* thiz */, jint note,
                                      jint velocity) {
    sink().engine().noteOn(note, velocity);
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_noteOff(JNIEnv* /* env */, jobject /* thiz */, jint note) {
    sink().engine().noteOff(note);
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_allNotesOff(JNIEnv* /* env */, jobject /* thiz */) {
    sink().engine().allNotesOff();
}

JNIEXPORT jint JNICALL
Java_com_koda_daw_NativeEngine_setPattern(JNIEnv* env, jobject /* thiz */, jintArray notes,
                                          jint lengthTicks) {
    if (notes == nullptr) return 0;
    const jsize length = env->GetArrayLength(notes);
    std::vector<jint> data(static_cast<size_t>(length));
    env->GetIntArrayRegion(notes, 0, length, data.data());
    return sink().engine().setPattern(data.data(), length / 4, lengthTicks);
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_setTempo(JNIEnv* /* env */, jobject /* thiz */, jdouble bpm) {
    sink().engine().setTempo(bpm);
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_transportPlay(JNIEnv* /* env */, jobject /* thiz */) {
    sink().engine().transportPlay();
}

JNIEXPORT void JNICALL
Java_com_koda_daw_NativeEngine_transportStop(JNIEnv* /* env */, jobject /* thiz */) {
    sink().engine().transportStop();
}

}  // extern "C"
