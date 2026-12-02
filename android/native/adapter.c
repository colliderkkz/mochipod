#include <jni.h>
#include <stdarg.h>
#ifndef __LP64__
#include <time64.h>
#endif
#include "plugin.h"
/* Compile these unchanged so review screens can also use the original LCD font. */
#include "../../src/render/lcd.c"
#include "pad.h"
#include "touch.h"
static void save_touch(bool enabled);
static void open_icons(void);
static void open_colors(void);
static void clock_touch_layout(int choice,bool resume,bool count)
{
    TouchLayout m={.page=-1,.selection=choice};
    if (initial_touch) {
        if (choice) {
            target(&m,4,158,300,182,CMD_OK,-1);
            target(&m,4,183,300,209,CMD_BACK,-1);
        } else {
            target(&m,4,126,300,151,CMD_BACK,-1);
            if (resume) target(&m,4,153,300,178,CMD_OK,-1);
            if (resume && count) target(&m,4,179,300,207,CMD_NEXT,-1);
        }
    }
    publish_layout(&m);
}
static int clock_touch_button(int event)
{
    const TouchTarget *t=event_target(event);
    if (!t || layout.page!=-1) return BUTTON_NONE;
    return t->command==CMD_BACK?BUTTON_MENU:t->command==CMD_OK?BUTTON_SELECT:BUTTON_PLAY;
}
#define wheel_command pad_command
#include "../../src/platform/rockbox.c"
#undef wheel_command

static JNIEnv *env;
static jobject host;
static jmethodID clock_method,poll_method,frame_method,note_method,message_method;
static jmethodID touch_method,icons_method,colors_method;
static void open_colors(void) { (*env)->CallVoidMethod(env,host,colors_method); }
static void open_icons(void) { (*env)->CallVoidMethod(env,host,icons_method); }
static void save_touch(bool enabled) { initial_touch=enabled;(*env)->CallVoidMethod(env,host,touch_method,(jboolean)enabled); }
static int directory;
static long ticks;
static Display screen;

static void sample_tick(void) {
    struct timespec t;
    clock_gettime(CLOCK_BOOTTIME,&t);
    ticks=t.tv_sec*HZ+t.tv_nsec/10000000;
}
static struct tm *local_clock(void) {
    static struct tm date;
    int64_t t=(*env)->CallLongMethod(env,host,clock_method);
#ifdef __LP64__
    struct tm *valid=localtime_r(&t,&date);
#else
    struct tm *valid=localtime64_r(&t,&date);
#endif
    if (!valid) memset(&date,0,sizeof date); /* civil_minute rejects year 1900. */
    return &date;
}
static int open_file(const char *path,int flags,...) {return openat(directory,path,flags,0600);}
static bool exists(const char *p) {return faccessat(directory,p,F_OK,0)==0;}
static int remove_file(const char *p) {return unlinkat(directory,p,0);}
static int replace(const char *a,const char *b) {
    int result=renameat(directory,a,directory,b);
    if (!result) fsync(directory);
    return result;
}
static off_t file_size(int fd) {struct stat s;return fstat(fd,&s)==0?s.st_size:-1;}
static ssize_t durable_write(int fd,const void *data,size_t n) {
    ssize_t count=write(fd,data,n);
    return count==(ssize_t)n && fsync(fd)<0?-1:count;
}
static void noop(int n) {(void)n;}
static void backdrop(void *p) {(void)p;}
static void bitmap(const uint8_t *bytes,int x,int y,int w,int h) {
    for(int row=0;row<h/8;row++) memcpy(&screen.bits[y/8+row][x],bytes+row*w,w);
}
static void flush(void) {
    jbyteArray bytes=(*env)->NewByteArray(env,sizeof screen);
    if (!bytes) return;
    (*env)->SetByteArrayRegion(env,bytes,0,sizeof screen,(jbyte *)&screen);
    int count=layout.count;
    jintArray regions=(*env)->NewIntArray(env,count*4);
    if (!regions) {(*env)->DeleteLocalRef(env,bytes);return;}
    for (int i=0;i<count;i++) (*env)->SetIntArrayRegion(env,regions,4*i,4,layout.targets[i].rect);
    (*env)->CallVoidMethod(env,host,frame_method,bytes,regions,TOUCH_EVENT+(touch_generation<<4));
    (*env)->DeleteLocalRef(env,regions);
    (*env)->DeleteLocalRef(env,bytes);
}
static void flush_rect(int x,int y,int w,int h) {(void)x;(void)y;(void)w;(void)h;flush();}
static void clear(void) {memset(&screen,0,sizeof screen);}
static void line(int x,int y,const char *s) {
    if (!strcmp(s,"Check date/time in Rockbox.")) s="Check Android date and time.";
    char buf[96];
    if (initial_touch && (!strncmp(s,"SELECT: ",8) || !strncmp(s,"MENU: ",6) || !strncmp(s,"PLAY: ",6)))
        s=strchr(s,' ')+1;
    else if (!strncmp(s,"SELECT:",7)) {snprintf(buf,sizeof buf,"B:%s",s+7);s=buf;}
    else if (!strncmp(s,"MENU:",5)) {snprintf(buf,sizeof buf,"C:%s",s+5);s=buf;}
    else if (!strncmp(s,"PLAY:",5)) {snprintf(buf,sizeof buf,"A:%s",s+5);s=buf;}
    write_text(&screen,x,y,s,&menu,1);
}
static void formatted(int x,int y,const char *format,...) {
    char buf[96];va_list args;va_start(args,format);
    vsnprintf(buf,sizeof buf,format,args);va_end(args);line(x,y,buf);
}
static void message(int duration,const char *s) {
    (void)duration;
    jstring msg=(*env)->NewStringUTF(env,s);
    (*env)->CallVoidMethod(env,host,message_method,msg);
    (*env)->DeleteLocalRef(env,msg);
}
static void note(unsigned hz,unsigned ms,unsigned volume) {
    (*env)->CallVoidMethod(env,host,note_method,(jint)hz,(jint)ms,(jint)volume);
}
static int poll_event(long timeout) {
    int result=(*env)->CallIntMethod(env,host,poll_method,(jint)(timeout*10));
    sample_tick();
    if (result>=TOUCH_EVENT) return result;
    if (result & 1024) {
        int button=result & BUTTON_MAIN;
        if (button==BUTTON_LEFT) keys[CLICK_LEFT]=(PadKey){0};
        if (button==BUTTON_RIGHT) keys[CLICK_RIGHT]=(PadKey){0};
        if (button==BUTTON_SELECT) keys[CLICK_CENTER]=(PadKey){0};
        return BUTTON_NONE;
    }
    if (result==BUTTON_MAIN || pet.clock_hold) memset(keys,0,sizeof keys);
    if (pet.clock_hold) {
        int button=result & BUTTON_MAIN;
        if (result & BUTTON_REPEAT) return BUTTON_NONE;
        if (button==BUTTON_LEFT) return BUTTON_PLAY | (result & BUTTON_REL);
        if (button==BUTTON_RIGHT) return BUTTON_MENU | (result & BUTTON_REL);
    }
    return result;
}
static int event(int btn) {return btn;}
static int system_event(int btn,void (*save)(void *),void *ctx) {
    if (btn==SYS_USB_CONNECTED) save(ctx);
    return btn;
}
static const struct AndroidPlatform android_api={
    .current_tick=&ticks,.get_time=local_clock,.open=open_file,.filesize=file_size,
    .read=read,.write=durable_write,.close=close,.rename=replace,.remove=remove_file,
    .file_exists=exists,.memcmp=memcmp,.memcpy=memcpy,
    .lcd_set_backdrop=backdrop,.lcd_set_background=noop,.lcd_set_foreground=noop,
    .lcd_set_drawmode=noop,.lcd_setfont=noop,.lcd_mono_bitmap=bitmap,
    .lcd_update_rect=flush_rect,.lcd_update=flush,.lcd_clear_display=clear,
    .lcd_putsxy=line,.lcd_putsxyf=formatted,.splash=message,.beep_play=note,
    .button_get_w_tmo=poll_event,.default_event_handler=event,.default_event_handler_ex=system_event
};
const struct AndroidPlatform *const rb=&android_api;

/* Called only on the game thread, from its blocking poll callback. */
JNIEXPORT jboolean JNICALL Java_org_mochipod_v3_Game_checkpoint(JNIEnv *e,jobject self) {
    (void)e;(void)self;return persist();
}
JNIEXPORT jint JNICALL Java_org_mochipod_v3_Game_runGame(JNIEnv *e,jobject self,jstring path,jboolean direct) {
    env=e;host=self;initial_touch=direct;layout=(TouchLayout){0};
    const char *p=(*e)->GetStringUTFChars(e,path,NULL);
    directory=open(p,O_RDONLY|O_DIRECTORY);
    (*e)->ReleaseStringUTFChars(e,path,p);
    if (directory<0) return PLUGIN_ERROR;
    jclass cls=(*e)->GetObjectClass(e,self);
    clock_method=(*e)->GetMethodID(e,cls,"wallSeconds","()J");
    poll_method=(*e)->GetMethodID(e,cls,"poll","(I)I");
    frame_method=(*e)->GetMethodID(e,cls,"frame","([B[II)V");
    colors_method=(*e)->GetMethodID(e,cls,"openColors","()V");
    icons_method=(*e)->GetMethodID(e,cls,"openIcons","()V");
    touch_method=(*e)->GetMethodID(e,cls,"saveTouch","(Z)V");
    note_method=(*e)->GetMethodID(e,cls,"note","(III)V");
    message_method=(*e)->GetMethodID(e,cls,"message","(Ljava/lang/String;)V");
    sample_tick();clear();
    int status=plugin_start(NULL);
    close(directory);return status;
}
