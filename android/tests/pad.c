/* Compile with src/input/wheel.c and the core C sources from the repository root. */
#include "../native/pad.h"
#include <assert.h>

static Ui ui;
static WheelInput wheel;
static enum Command edge(enum Control key,enum Phase phase)
{
    return pad_command(&wheel,&ui,key,phase,100,100);
}
int main(void)
{
    ui.page=HOME;
    assert(edge(CLICK_LEFT,PRESSED)==CMD_NEXT);
    assert(edge(CLICK_LEFT,REPEATED)==CMD_NEXT);
    assert(edge(CLICK_LEFT,RELEASED)==CMD_NONE);
    assert(edge(CLICK_CENTER,PRESSED)==CMD_NONE);
    assert(edge(CLICK_CENTER,REPEATED)==CMD_STATUS);
    assert(edge(CLICK_CENTER,RELEASED)==CMD_NONE);
    assert(edge(CLICK_RIGHT,PRESSED)==CMD_NONE);
    assert(edge(CLICK_RIGHT,REPEATED)==CMD_EXIT);
    assert(edge(CLICK_RIGHT,RELEASED)==CMD_NONE);
    for (int mode=0;mode<2;mode++) {
        ui.mode=mode;
        ui.page=PLAYING;
        assert(edge(CLICK_LEFT,PRESSED)==CMD_LEFT);
        assert(edge(CLICK_RIGHT,PRESSED)==CMD_RIGHT);
        assert(edge(CLICK_CENTER,PRESSED)==CMD_OK);
        ui.page=GAMES;
        assert(edge(CLICK_CENTER,RELEASED)==CMD_NONE);
        assert(edge(CLICK_LEFT,RELEASED)==CMD_NONE);
        assert(edge(CLICK_RIGHT,RELEASED)==CMD_NONE);
        ui.page=EXIT_ASK;
        assert(edge(CLICK_RIGHT,PRESSED)==CMD_NONE);
        assert(edge(CLICK_RIGHT,REPEATED)==CMD_NONE);
        assert(edge(CLICK_RIGHT,RELEASED)==(mode==CLASSIC_V3?CMD_CANCEL:CMD_BACK));
        assert(edge(CLICK_CENTER,PRESSED)==CMD_NONE);
        assert(edge(CLICK_CENTER,RELEASED)==CMD_OK);
    }
    ui.page=SHOP_CODE;
    ui.mode=CLASSIC_V3;
    assert(edge(CLICK_LEFT,PRESSED)==CMD_LEFT);
    assert(edge(CLICK_CENTER,PRESSED)==CMD_OK);
    assert(edge(CLICK_RIGHT,PRESSED)==CMD_RIGHT);
    return 0;
}
