/* Build with -D__ANDROID__, the core C sources and the repository include paths.
   JNI rectangles contain 32-bit coordinates; this test runs without a JVM. */
#include <assert.h>
#include <string.h>
#include <stdint.h>
typedef int32_t jint;
#include "../../src/render/lcd.c"
#include "../native/touch.h"

static Display display;
static void check(const Pet *p,Ui *u) {
    touch_layout(&display,p,u);
    for(int i=0;i<layout.count;i++) {
        const jint *a=layout.targets[i].rect;
        assert(a[0]>=0 && a[1]>=0 && a[2]<=320 && a[3]<=240);
        assert(a[0]<a[2] && a[1]<a[3]);
        for(int j=0;j<i;j++) {
            const jint *b=layout.targets[j].rect;
            assert(a[0]>=b[2] || b[0]>=a[2] || a[1]>=b[3] || b[1]>=a[3]);
        }
    }
}
int main(void) {
    Pet p;
    pet_new(&p,civil_minute(2026,12,1,12,0));
    p.setup=0;p.stage=ADULT;p.character=V3_MAMETCHI;
    Ui u={.page=HOME,.direct_touch=true};
    check(&p,&u);
    assert(layout.count==10);
    int home=TOUCH_EVENT+(touch_generation<<4);
    for(int i=0;i<10;i++) {
        assert(touch_command(home+i,&u)==CMD_OK && u.icon==i);
    }
    for(int page=TITLE;page<=INTERACTION;page++) {
        u.page=page;check(&p,&u);
        if(page==WEDDING || page==USING_ITEM || page==NOTICE) assert(!layout.count);
    }
    assert(touch_command(home,&u)==CMD_NONE);
    for(int game=GET;game<ACTIVITIES;game++) {
        u.page=PLAYING;u.play=(Play){.type=game,.ticks=10,.lane=1};
        check(&p,&u);
        assert(layout.count>0);
        if (game==FLAG) {
            assert(layout.count==2 && layout.targets[0].command==CMD_LEFT && layout.targets[1].command==CMD_RIGHT);
        }
        if (game==HEADING) {
            assert(layout.count==3 && layout.targets[0].command==CMD_LEFT &&
                layout.targets[1].command==CMD_OK && layout.targets[2].command==CMD_RIGHT);
        }
        if (game==MEMORY) {
            assert(layout.count==3);
            u.play.length=3;check(&p,&u);assert(layout.count==0);
        }
        u.play.finish_ticks=2;check(&p,&u);assert(layout.count==0);
        u.play.done=true;check(&p,&u);
        assert(layout.count==1 && layout.targets[0].command==CMD_OK && layout.targets[0].rect[3]<84);
    }
    u.page=HOME;u.direct_touch=initial_touch;
    check(&p,&u);assert(layout.count==0);
    return 0;
}
