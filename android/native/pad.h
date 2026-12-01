#pragma once
#include "../../src/input/wheel.h"

/* Capture each finger's binding on press. A game ending under a held key must
   not turn that release into a menu action. Only the game thread uses this. */
typedef struct {
    enum Page page;
    enum Command release, hold;
} PadKey;
static PadKey keys[CLICK_RIGHT+1];

static enum Command pad_command(WheelInput *wheel,const Ui *ui,enum Control key,
                                enum Phase phase,uint32_t tick,unsigned hz)
{
    if (key!=CLICK_LEFT && key!=CLICK_CENTER && key!=CLICK_RIGHT)
        return wheel_command(wheel,ui,key,phase,tick,hz);

    PadKey *binding=&keys[key];
    if (phase!=PRESSED) {
        bool repeat=phase==REPEATED;
        enum Command cmd=repeat?binding->hold:binding->release;
        if (ui->page!=binding->page) cmd=CMD_NONE;
        if (!repeat || (cmd!=CMD_NONE && cmd!=CMD_NEXT)) *binding=(PadKey){0};
        return cmd;
    }

    *binding=(PadKey){.page=ui->page};
    bool playing=ui->page==PLAYING && !ui->play.done;
    bool code=ui->page==SHOP_CODE && ui->mode==CLASSIC_V3;
    /* Each Android touch already has a unique down edge. Let the original
       decoder choose the A/B/C actions for games and classic password entry. */
    WheelInput touch={0};
    if (playing || code) return wheel_command(&touch,ui,key,PRESSED,tick,hz);
    if (key==CLICK_LEFT) {
        binding->hold=CMD_NEXT;
        return CMD_NEXT;
    }
    if (key==CLICK_RIGHT) {
        binding->release=ui->mode==CLASSIC_V3?CMD_CANCEL:CMD_BACK;
        if (!ui_confirm_prompt(ui->page)) binding->hold=CMD_EXIT;
    } else {
        binding->release=CMD_OK;
        if (ui->page==HOME || ui->page==STATUS) binding->hold=CMD_STATUS;
    }
    return CMD_NONE;
}
