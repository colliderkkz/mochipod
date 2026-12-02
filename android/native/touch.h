#pragma once
#include <stdlib.h>

/* LCD coordinates use half-open rectangles, in the same space as draw_frame.
   Each queued tap identifies both its region and the layout seen on press. */
enum { TOUCH_EVENT=65536 };
typedef struct { jint rect[4]; enum Command command; int choice; } TouchTarget;
typedef struct {
    int page, selection, step, round, count;
    TouchTarget targets[10];
} TouchLayout;
static TouchLayout layout;
static int touch_generation;
static bool initial_touch;

static void target(TouchLayout *m,int l,int t,int r,int b,enum Command cmd,int choice)
{
    m->targets[m->count++]=(TouchTarget){{l,t,r,b},cmd,choice};
}

static bool publish_layout(const TouchLayout *next)
{
    if (!memcmp(&layout,next,sizeof layout)) return false;
    layout=*next;
    touch_generation=(touch_generation+1)&0xffffff;
    return true;
}

static const TouchTarget *event_target(int event)
{
    if (event<TOUCH_EVENT) return NULL;
    int offset=event-TOUCH_EVENT, i=offset&15;
    return (offset>>4)==touch_generation && i<layout.count ? &layout.targets[i] : NULL;
}

static bool touch_layout(Display *d,const Pet *p,const Ui *u)
{
    TouchLayout m={.page=u->page,.selection=u->choice};
    bool browse=false;
    if (u->direct_touch) switch (u->page) {
    case TITLE: case CLOCK: case PROGRESS:
        target(&m,24,48,296,191,CMD_OK,-1);break;
    case HOME:
        m.step=p->setup;
        if (p->setup) {
            browse=p->setup!=REVEAL_BABY;
            target(&m,34,p->setup==REVEAL_BABY?152:90,286,185,CMD_OK,-1);
        } else if (p->paused) target(&m,48,126,272,182,CMD_OK,-1);
        else if (p->character!=V3_EGG && !u->growth_frames) {
            for (int i=0;i<10;i++) {
                int x=12+60*(i%5), y=i<5?0:198;
                target(&m,x,y,x+60,y+42,CMD_OK,i);
            }
        }
        break;
    case FOOD: case DISH: case TRAIN: case ACTIV_MENU: case GAMES:
    case NOTEBOOK: case SETTINGS: case OPTIONS: case INPUT_MODE:
    case ITEMS: case SHOP: case JOURNAL: case LINEAGE: case PASSWORD:
    case SHOP_CODE: case DONATION:
        browse=ui_count(u,p)>1;
        if (ui_count(u,p)>0) {
            int top=86,bottom=156;
            switch (u->page) {
            case FOOD: case DISH: top=61;bottom=174;break;
            case ITEMS: case SHOP: case JOURNAL: case LINEAGE: top=48;bottom=188;break;
            case DONATION: case PASSWORD: case SHOP_CODE: top=126;bottom=177;break;
            default: break;
            }
            enum Command cmd=CMD_OK;
            if (u->page==SHOP_CODE && u->mode==CLASSIC_V3)
                cmd=((enum Command[]){CMD_LEFT,CMD_OK,CMD_RIGHT})[u->choice];
            m.step=u->digits;
            target(&m,32,top,288,bottom,cmd,-1);
        }
        break;
    case STATUS: case DISPLAY_TEST: case SOUVENIRS: case MEMORIAL:
        browse=ui_count(u,p)>1;
        if (browse) target(&m,32,48,288,192,CMD_NEXT,-1);
        break;
    case INTERACTION:
        target(&m,45,82,275,129,CMD_OK,0);
        target(&m,45,134,275,186,CMD_OK,1);break;
    case DONATE_ASK: case CLAIM: case EXIT_ASK: case HATCH_ASK: case REPLACE_ASK: {
        int y=u->page==CLAIM?125:115;
        target(&m,48,y,272,y+34,CMD_OK,-1);
        target(&m,48,y+34,272,y+68,CMD_BACK,-1);break;
    }
    case CLERK:
        target(&m,30,80,288,140,CMD_OK,-1);
        target(&m,32,145,288,185,CMD_NEXT,-1);break;
    case OFFER:
        target(&m,11,166,168,194,CMD_OK,-1);
        target(&m,178,166,310,194,CMD_BACK,-1);break;
    case DEPARTURE:
        if (!p->family.event_age) target(&m,30,150,290,190,CMD_OK,-1);
        break;
    case PLAYING: {
        const Play *g=&u->play;
        m.step=g->type;m.round=g->round;
        /* Keep the result's dismissal outside the live game's response area. */
        if (g->done) target(&m,96,47,224,82,CMD_OK,-1);
        else if (!g->finish_ticks) switch (g->type) {
        case GET:
            for (int i=0;i<3;i++) {
                int x=45+i*84, delta=i-g->lane;
                if (delta!=0)
                    target(&m,x,132,x+70,190,delta<0?CMD_LEFT:CMD_RIGHT,-1);
            }
            break;
        case HEADING:
            for (int lane=0;lane<3;lane++) {
                int x=48+lane*84;
                enum Command cmd=lane==g->lane?CMD_OK:lane<g->lane?CMD_LEFT:CMD_RIGHT;
                if (lane!=g->lane) stamp(d,x+23,156,arrows[lane<g->lane?0:2],5,5,3);
                target(&m,x,136,x+68,192,cmd,-1);
            }
            break;
        case BUMP:
            if (g->answered || g->ticks>=BUMP_ENTRY_TICKS) {
                m.selection=g->answered;
                target(&m,62,48,258,105,CMD_OK,-1);
            }
            break;
        case SPRINT: target(&m,32,84,242,138,CMD_OK,-1);break;
        case FLAG:
            /* Both response flags stay in fixed positions, including on decoy rounds. */
            for (int side=0;side<2;side++) {
                int x=84+side*128;
                stamp(d,x+2,161,flags[side],5,5,4);
                target(&m,x-20,149,x+42,192,side?CMD_RIGHT:CMD_LEFT,-1);
            }
            break;
        case MEMORY:
            if (g->ticks>=5*g->length) {
                for (int i=0;i<3;i++) {
                    int x=64+84*i;
                    stamp(d,x+2,161,arrows[i],5,5,4);
                    target(&m,x-19,149,x+44,192,((enum Command[]){CMD_LEFT,CMD_OK,CMD_RIGHT})[i],-1);
                }
            }
            break;
        default: break;
        }
        break;
    }
    default: break;
    }
    if (browse) {
        for (int i=0;i<2;i++) {
            int x=i?308:10;
            for (int j=0;j<5;j++) block(d,x+(i?-1:1)*abs(2-j)*3,107+j*3,3,3);
            target(&m,i?288:0,81,i?320:32,151,i?CMD_NEXT:CMD_PREV,-1);
        }
    }
    return publish_layout(&m);
}

static enum Command touch_command(int event,Ui *u)
{
    const TouchTarget *t=event_target(event);
    if (!t || !u->direct_touch || (int)u->page!=layout.page) return CMD_NONE;
    if (t->choice>=0) {
        if (u->page==HOME) u->icon=t->choice;
        else u->choice=t->choice;
    }
    return t->command;
}
