#include <jni.h>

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

}  // extern "C"
