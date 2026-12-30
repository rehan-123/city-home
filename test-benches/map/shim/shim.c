#include <jni.h>
#include <EGL/egl.h>
#include <GLES3/gl3.h>
static GLuint ms_f,rs_f;static int VW,VH;
#include <stdio.h>
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glClearColor(JNIEnv*e,jclass k,jfloat a,jfloat b,jfloat c,jfloat d){glClearColor(a,b,c,d);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glClear(JNIEnv*e,jclass k,jint m){glClear(m);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glEnable(JNIEnv*e,jclass k,jint c){glEnable(c);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDisable(JNIEnv*e,jclass k,jint c){glDisable(c);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDepthMask(JNIEnv*e,jclass k,jboolean b){glDepthMask(b);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDepthFunc(JNIEnv*e,jclass k,jint f){glDepthFunc(f);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBlendFunc(JNIEnv*e,jclass k,jint a,jint b){glBlendFunc(a,b);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBlendFuncSeparate(JNIEnv*e,jclass k,jint a,jint b,jint c,jint d){glBlendFuncSeparate(a,b,c,d);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glViewport(JNIEnv*e,jclass k,jint x,jint y,jint w,jint h){glViewport(x,y,w,h);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glLineWidth(JNIEnv*e,jclass k,jfloat w){glLineWidth(w);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glFinish(JNIEnv*e,jclass k){glFinish();}
JNIEXPORT jint JNICALL Java_android_opengl_GLES20_glGetError(JNIEnv*e,jclass k){return glGetError();}
JNIEXPORT jint JNICALL Java_android_opengl_GLES20_glCreateShader(JNIEnv*e,jclass k,jint t){return glCreateShader(t);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glCompileShader(JNIEnv*e,jclass k,jint s){glCompileShader(s);}
JNIEXPORT jint JNICALL Java_android_opengl_GLES20_glCreateProgram(JNIEnv*e,jclass k){return glCreateProgram();}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glAttachShader(JNIEnv*e,jclass k,jint p,jint s){glAttachShader(p,s);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glLinkProgram(JNIEnv*e,jclass k,jint p){glLinkProgram(p);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUseProgram(JNIEnv*e,jclass k,jint p){glUseProgram(p);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDeleteShader(JNIEnv*e,jclass k,jint s){glDeleteShader(s);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDeleteProgram(JNIEnv*e,jclass k,jint s){glDeleteProgram(s);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glShaderSource(JNIEnv*e,jclass k,jint s,jstring x){const char*q=(*e)->GetStringUTFChars(e,x,0);glShaderSource(s,1,&q,0);(*e)->ReleaseStringUTFChars(e,x,q);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBindAttribLocation(JNIEnv*e,jclass k,jint p,jint i,jstring x){const char*q=(*e)->GetStringUTFChars(e,x,0);glBindAttribLocation(p,i,q);(*e)->ReleaseStringUTFChars(e,x,q);}
JNIEXPORT jint JNICALL Java_android_opengl_GLES20_glGetUniformLocation(JNIEnv*e,jclass k,jint p,jstring x){const char*q=(*e)->GetStringUTFChars(e,x,0);int r=glGetUniformLocation(p,q);(*e)->ReleaseStringUTFChars(e,x,q);return r;}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glGetShaderiv(JNIEnv*e,jclass k,jint s,jint p,jintArray r,jint o){GLint v;glGetShaderiv(s,p,&v);jint w=v;(*e)->SetIntArrayRegion(e,r,o,1,&w);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glGetProgramiv(JNIEnv*e,jclass k,jint s,jint p,jintArray r,jint o){GLint v;glGetProgramiv(s,p,&v);jint w=v;(*e)->SetIntArrayRegion(e,r,o,1,&w);}
JNIEXPORT jstring JNICALL Java_android_opengl_GLES20_glGetShaderInfoLog(JNIEnv*e,jclass k,jint s){char b[4096]={0};glGetShaderInfoLog(s,4095,0,b);return (*e)->NewStringUTF(e,b);}
JNIEXPORT jstring JNICALL Java_android_opengl_GLES20_glGetProgramInfoLog(JNIEnv*e,jclass k,jint s){char b[4096]={0};glGetProgramInfoLog(s,4095,0,b);return (*e)->NewStringUTF(e,b);}
JNIEXPORT jstring JNICALL Java_android_opengl_GLES20_glGetString(JNIEnv*e,jclass k,jint s){return (*e)->NewStringUTF(e,(const char*)glGetString(s));}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform1i(JNIEnv*e,jclass k,jint l,jint a){glUniform1i(l,a);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform1f(JNIEnv*e,jclass k,jint l,jfloat a){glUniform1f(l,a);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform2f(JNIEnv*e,jclass k,jint l,jfloat a,jfloat b){glUniform2f(l,a,b);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform3f(JNIEnv*e,jclass k,jint l,jfloat a,jfloat b,jfloat c){glUniform3f(l,a,b,c);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform4f(JNIEnv*e,jclass k,jint l,jfloat a,jfloat b,jfloat c,jfloat d){glUniform4f(l,a,b,c,d);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform4fv(JNIEnv*e,jclass k,jint l,jint n,jfloatArray v,jint o){jfloat*q=(*e)->GetFloatArrayElements(e,v,0);glUniform4fv(l,n,q+o);(*e)->ReleaseFloatArrayElements(e,v,q,JNI_ABORT);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniform1fv(JNIEnv*e,jclass k,jint l,jint n,jfloatArray v,jint o){jfloat*q=(*e)->GetFloatArrayElements(e,v,0);glUniform1fv(l,n,q+o);(*e)->ReleaseFloatArrayElements(e,v,q,JNI_ABORT);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glUniformMatrix4fv(JNIEnv*e,jclass k,jint l,jint n,jboolean t,jfloatArray v,jint o){jfloat*q=(*e)->GetFloatArrayElements(e,v,0);glUniformMatrix4fv(l,n,t,q+o);(*e)->ReleaseFloatArrayElements(e,v,q,JNI_ABORT);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glEnableVertexAttribArray(JNIEnv*e,jclass k,jint i){glEnableVertexAttribArray(i);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDisableVertexAttribArray(JNIEnv*e,jclass k,jint i){glDisableVertexAttribArray(i);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glVertexAttribPointer(JNIEnv*e,jclass k,jint i,jint n,jint t,jboolean z,jint s,jint o){glVertexAttribPointer(i,n,t,z,s,(void*)(long)o);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBindBuffer(JNIEnv*e,jclass k,jint t,jint b){glBindBuffer(t,b);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBufferData(JNIEnv*e,jclass k,jint t,jint n,jobject b,jint u){glBufferData(t,n,b?(char*)(*e)->GetDirectBufferAddress(e,b):0,u);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glGenBuffers(JNIEnv*e,jclass k,jint n,jintArray r,jint o){GLuint v[64];glGenBuffers(n,v);(*e)->SetIntArrayRegion(e,r,o,n,(jint*)v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDeleteBuffers(JNIEnv*e,jclass k,jint n,jintArray r,jint o){GLuint v[64];(*e)->GetIntArrayRegion(e,r,o,n,(jint*)v);glDeleteBuffers(n,v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glGenTextures(JNIEnv*e,jclass k,jint n,jintArray r,jint o){GLuint v[64];glGenTextures(n,v);(*e)->SetIntArrayRegion(e,r,o,n,(jint*)v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDeleteTextures(JNIEnv*e,jclass k,jint n,jintArray r,jint o){GLuint v[64];(*e)->GetIntArrayRegion(e,r,o,n,(jint*)v);glDeleteTextures(n,v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glActiveTexture(JNIEnv*e,jclass k,jint t){glActiveTexture(t);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glBindTexture(JNIEnv*e,jclass k,jint t,jint b){glBindTexture(t,b);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glTexParameteri(JNIEnv*e,jclass k,jint t,jint p,jint v){glTexParameteri(t,p,v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glGenerateMipmap(JNIEnv*e,jclass k,jint t){glGenerateMipmap(t);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glPixelStorei(JNIEnv*e,jclass k,jint p,jint v){glPixelStorei(p,v);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glTexImage2D(JNIEnv*e,jclass k,jint t,jint l,jint f,jint w,jint h,jint b,jint g,jint y,jobject d){glTexImage2D(t,l,f,w,h,b,g,y,d?(*e)->GetDirectBufferAddress(e,d):0);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDrawArrays(JNIEnv*e,jclass k,jint m,jint f,jint n){glDrawArrays(m,f,n);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glDrawElements(JNIEnv*e,jclass k,jint m,jint n,jint t,jint o){glDrawElements(m,n,t,(void*)(long)o);}
JNIEXPORT void JNICALL Java_android_opengl_GLES20_glReadPixels(JNIEnv*e,jclass k,jint x,jint y,jint w,jint h,jint f,jint t,jobject b){glBindFramebuffer(GL_READ_FRAMEBUFFER,ms_f);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,rs_f);glBlitFramebuffer(0,0,VW,VH,0,0,VW,VH,GL_COLOR_BUFFER_BIT,GL_NEAREST);glBindFramebuffer(GL_FRAMEBUFFER,rs_f);glReadPixels(x,y,w,h,f,t,(*e)->GetDirectBufferAddress(e,b));glBindFramebuffer(GL_FRAMEBUFFER,ms_f);}
JNIEXPORT jstring JNICALL Java_android_opengl_GLES20_open(JNIEnv*e,jclass k,jint w,jint h,jint ms){EGLDisplay d=eglGetDisplay(EGL_DEFAULT_DISPLAY);EGLint a,b,n;if(!eglInitialize(d,&a,&b))return (*e)->NewStringUTF(e,"no egl");
EGLint ca[]={EGL_SURFACE_TYPE,EGL_PBUFFER_BIT,EGL_RENDERABLE_TYPE,EGL_OPENGL_ES3_BIT,EGL_RED_SIZE,8,EGL_ALPHA_SIZE,8,EGL_NONE};EGLConfig c;if(!eglChooseConfig(d,ca,&c,1,&n)||n<1)return (*e)->NewStringUTF(e,"no config");
eglBindAPI(EGL_OPENGL_ES_API);EGLint xa[]={EGL_CONTEXT_CLIENT_VERSION,3,EGL_NONE};EGLContext x=eglCreateContext(d,c,EGL_NO_CONTEXT,xa);EGLint pa[]={EGL_WIDTH,16,EGL_HEIGHT,16,EGL_NONE};EGLSurface s=eglCreatePbufferSurface(d,c,pa);if(!eglMakeCurrent(d,s,s,x))return (*e)->NewStringUTF(e,"no current");
VW=w;VH=h;GLuint r[3];glGenRenderbuffers(3,r);glGenFramebuffers(1,&ms_f);glGenFramebuffers(1,&rs_f);glBindFramebuffer(GL_FRAMEBUFFER,rs_f);glBindRenderbuffer(GL_RENDERBUFFER,r[0]);glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,w,h);glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,r[0]);
glBindFramebuffer(GL_FRAMEBUFFER,ms_f);glBindRenderbuffer(GL_RENDERBUFFER,r[1]);glRenderbufferStorageMultisample(GL_RENDERBUFFER,ms,GL_RGBA8,w,h);glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,r[1]);glBindRenderbuffer(GL_RENDERBUFFER,r[2]);glRenderbufferStorageMultisample(GL_RENDERBUFFER,ms,GL_DEPTH_COMPONENT16,w,h);glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,r[2]);
if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)return (*e)->NewStringUTF(e,"no fbo");return (*e)->NewStringUTF(e,(const char*)glGetString(GL_RENDERER));}
