/* xbased on Android (android_app.h). */
#include "native/app/android_app.h"

#include <SDL3/SDL.h>
#include <jni.h>
#include <unistd.h>

void nc_android_restart(int argc, const char *const *argv)
{
    JNIEnv *env = SDL_GetAndroidJNIEnv();
    jobject activity = SDL_GetAndroidActivity();
    if (env && activity) {
        jclass cls = (*env)->GetObjectClass(env, activity);
        jmethodID restart = (*env)->GetMethodID(env, cls, "restartApp", "([Ljava/lang/String;)V");
        jclass str = (*env)->FindClass(env, "java/lang/String");
        jobjectArray args = (*env)->NewObjectArray(env, argc, str, NULL);
        for (int i = 0; i < argc; i++) {
            jstring a = (*env)->NewStringUTF(env, argv[i]);
            (*env)->SetObjectArrayElement(env, args, i, a);
            (*env)->DeleteLocalRef(env, a);
        }
        (*env)->CallVoidMethod(env, activity, restart, args);
        sleep(3);       /* the new process ends this one (RestartActivity) */
    }
    _exit(0);
}

bool nc_android_fetch(const char *url, const char *to, int max_s, const char *accept)
{
    JNIEnv *env = SDL_GetAndroidJNIEnv();
    jobject activity = SDL_GetAndroidActivity();
    if (!env || !activity || (*env)->PushLocalFrame(env, 8) != 0) {
        return false;
    }
    jclass cls = (*env)->GetObjectClass(env, activity);
    jmethodID fetch = (*env)->GetMethodID(env, cls, "fetch",
                                          "(Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)Z");
    const bool ok = (*env)->CallBooleanMethod(env, activity, fetch, (*env)->NewStringUTF(env, url),
                                              (*env)->NewStringUTF(env, to), (jint)max_s,
                                              accept ? (*env)->NewStringUTF(env, accept) : NULL);
    (*env)->PopLocalFrame(env, NULL);
    (*env)->DeleteLocalRef(env, activity);
    return ok;
}
