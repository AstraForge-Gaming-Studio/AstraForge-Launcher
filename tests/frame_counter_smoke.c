#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>
#include "frame_counter.h"

static void pause_ms(long ms) {
    struct timespec ts = { .tv_sec = 0, .tv_nsec = ms * 1000000L };
    nanosleep(&ts, 0);
}
static uint32_t sample_count(void) {
    uint32_t sum = 0;
    for (unsigned i = 0; i < ASTRAFORGE_FRAME_TIME_BUCKETS; i++) sum += astraforge_frame_time_bucket(i);
    return sum;
}
int main(void) {
    astraforge_record_frame();
    assert(astraforge_frames_available() && astraforge_frame_count() == 1 && sample_count() == 0);
    astraforge_set_frame_timing(1);
    astraforge_record_frame();
    pause_ms(5);
    astraforge_record_frame();
    assert(sample_count() == 1);
    astraforge_set_frame_timing(0);
    pause_ms(5);
    astraforge_record_frame();
    assert(sample_count() == 1);
    astraforge_set_frame_timing(1);
    astraforge_record_frame();
    assert(sample_count() == 1); /* no gap counted when resuming */
    pause_ms(5);
    astraforge_record_frame();
    assert(sample_count() == 2 && astraforge_frame_count() == 6);
    puts("Frame counter smoke tests passed");
}
