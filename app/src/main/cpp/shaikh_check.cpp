// Auto-generated watch library: libShaikhCheck.so
// The expected package name and the guard class path are XOR-encrypted.
// If the installed package name does not match, the process is intentionally
// terminated with a native trap (SIGILL) so a repackaged clone cannot run.
#include <jni.h>

static const unsigned char kPkg[23] = {0x48,0x34,0x32,0xE2,0xAF,0xFD,0xCD,0x7F,0xE4,0x2A,0x2B,0x8C,0xC4,0x2D,0x3B,0x65,0x4D,0x0F,0x57,0x82,0xBD,0x18,0x57};
static const unsigned char kCls[44] = {0x48,0x34,0x32,0xE3,0xAF,0xFD,0xCD,0x7F,0xE4,0x2B,0x2B,0x8C,0xC4,0x2D,0x3B,0x65,0x4D,0x0F,0x57,0x82,0xBD,0x18,0x57,0xDF,0x42,0xD3,0xDF,0x87,0xDD,0x11,0x09,0x7C,0x9A,0x35,0xCB,0x45,0x23,0x27,0xB5,0xA9,0x8B,0xF6,0x64,0xFF};

static void romio_dec(char* out, const unsigned char* in, int n) {
    static const unsigned char key[5] = {0x2B,0x7E,0x15,0xA3,0x49};
    for (int i = 0; i < n; i++) {
        out[i] = (char)(in[i] ^ key[i % 5] ^ ((i * 37) & 0xFF));
    }
    out[n] = 0;
}

static void crash_now() {
    __builtin_trap();
    for (;;) { }
}

static void verify_impl(JNIEnv* env, jobject, jobject context) {
    if (context == nullptr) crash_now();
    jclass ctxCls = env->GetObjectClass(context);
    if (ctxCls == nullptr) crash_now();
    jmethodID getPkg = env->GetMethodID(ctxCls, "getPackageName", "()Ljava/lang/String;");
    if (getPkg == nullptr) crash_now();
    jstring jname = (jstring) env->CallObjectMethod(context, getPkg);
    if (jname == nullptr) crash_now();
    const char* actual = env->GetStringUTFChars(jname, nullptr);
    if (actual == nullptr) crash_now();
    char expected[24];
    romio_dec(expected, kPkg, 23);
    int i = 0;
    bool same = true;
    while (true) {
        char a = actual[i];
        char b = expected[i];
        if (a != b) { same = false; break; }
        if (a == 0) break;
        i++;
    }
    env->ReleaseStringUTFChars(jname, actual);
    if (!same) crash_now();
}

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv((void**)&env, JNI_VERSION_1_6) != JNI_OK || env == nullptr) {
        crash_now();
    }
    char clsName[45];
    romio_dec(clsName, kCls, 44);
    jclass guard = env->FindClass(clsName);
    if (guard == nullptr) crash_now();
    static const JNINativeMethod methods[] = {
        { "verify", "(Landroid/content/Context;)V", (void*) verify_impl }
    };
    if (env->RegisterNatives(guard, methods, 1) != JNI_OK) crash_now();
    return JNI_VERSION_1_6;
}
