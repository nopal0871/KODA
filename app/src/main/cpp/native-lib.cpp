#include <jni.h>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_koda_daw_NativeEngine_status(JNIEnv* env, jobject /* thiz */) {
    return env->NewStringUTF("C++ native bridge loaded");
}
