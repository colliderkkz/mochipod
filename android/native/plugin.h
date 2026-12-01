#pragma once
#include <stdbool.h>
#include <stdint.h>
#include <fcntl.h>
#include <stdio.h>
#include <string.h>
#include <time.h>
#include <unistd.h>
#include <sys/stat.h>

#define HZ 100
#define TIME_BEFORE(a,b) ((a)<(b))
#define MAX(a,b) ((a)>(b)?(a):(b))
#define PLUGIN_GAMES_DATA_DIR "."
#define LCD_WIDTH 320
#define LCD_HEIGHT 240
enum { BUTTON_NONE, BUTTON_SCROLL_FWD=1, BUTTON_SCROLL_BACK=2, BUTTON_SELECT=4,
       BUTTON_MENU=8, BUTTON_PLAY=16, BUTTON_LEFT=32, BUTTON_RIGHT=64,
       BUTTON_MAIN=127, BUTTON_REL=128, BUTTON_REPEAT=256, SYS_USB_CONNECTED=512 };
enum plugin_status {PLUGIN_OK,PLUGIN_ERROR,PLUGIN_USB_CONNECTED};
enum { LCD_WHITE,LCD_BLACK,DRMODE_SOLID,FONT_SYSFIXED };
struct AndroidPlatform {
    long *current_tick;
    struct tm *(*get_time)(void);
    int (*open)(const char *,int,...);
    off_t (*filesize)(int);
    ssize_t (*read)(int,void *,size_t);
    ssize_t (*write)(int,const void *,size_t);
    int (*close)(int), (*rename)(const char *,const char *), (*remove)(const char *);
    bool (*file_exists)(const char *);
    int (*memcmp)(const void *,const void *,size_t);
    void *(*memcpy)(void *,const void *,size_t);
    void (*lcd_set_backdrop)(void *), (*lcd_set_background)(int), (*lcd_set_foreground)(int),
         (*lcd_set_drawmode)(int), (*lcd_setfont)(int);
    void (*lcd_mono_bitmap)(const uint8_t *,int,int,int,int);
    void (*lcd_update_rect)(int,int,int,int), (*lcd_update)(void), (*lcd_clear_display)(void);
    void (*lcd_putsxy)(int,int,const char *), (*lcd_putsxyf)(int,int,const char *,...);
    void (*splash)(int,const char *), (*beep_play)(unsigned,unsigned,unsigned);
    int (*button_get_w_tmo)(long), (*default_event_handler)(int),
        (*default_event_handler_ex)(int,void (*)(void *),void *);
};
extern const struct AndroidPlatform *const rb;
